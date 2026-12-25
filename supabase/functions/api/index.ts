import { type ChatPushTarget, notifyChatMessage } from "./push.ts";
import { createClient, type SupabaseClient } from "npm:@supabase/supabase-js@2";

const SUPABASE_URL = Deno.env.get("SUPABASE_URL") ?? "";
const SUPABASE_ANON_KEY = Deno.env.get("SUPABASE_ANON_KEY") ?? "";
const SUPABASE_SERVICE_ROLE_KEY = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "";
const ONESIGNAL_APP_ID = Deno.env.get("ONESIGNAL_APP_ID") ?? "";
const ONESIGNAL_API_KEY = Deno.env.get("ONESIGNAL_API_KEY") ?? "";

const corsHeaders: Record<string, string> = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
  "Access-Control-Allow-Methods": "GET, POST, PATCH, PUT, DELETE, OPTIONS",
};

class ApiError extends Error {
  constructor(
    public readonly status: number,
    public readonly code: string,
    message: string,
  ) {
    super(message);
  }
}

function json(data: unknown, status = 200): Response {
  if (status === 204) {
    return new Response(null, { status: 204, headers: corsHeaders });
  }
  return new Response(JSON.stringify(data), {
    status,
    headers: { ...corsHeaders, "Content-Type": "application/json" },
  });
}

function errorResponse(err: unknown): Response {
  if (err instanceof ApiError) {
    return json({ error: { code: err.code, message: err.message } }, err.status);
  }
  const msg = err instanceof Error ? err.message : String(err);
  if (msg.startsWith("UNAUTHORIZED:")) {
    return json({ error: { code: "unauthorized", message: msg.replace("UNAUTHORIZED:", "").trim() } }, 401);
  }
  if (msg.startsWith("FORBIDDEN:")) {
    return json({ error: { code: "forbidden", message: msg.replace("FORBIDDEN:", "").trim() } }, 403);
  }
  if (msg.startsWith("NOT_FOUND:")) {
    return json({ error: { code: "not_found", message: msg.replace("NOT_FOUND:", "").trim() } }, 404);
  }
  if (msg.startsWith("CONFLICT:")) {
    return json({ error: { code: "conflict", message: msg.replace("CONFLICT:", "").trim() } }, 409);
  }
  if (msg.startsWith("VALIDATION:")) {
    return json({ error: { code: "validation_error", message: msg.replace("VALIDATION:", "").trim() } }, 400);
  }
  console.error("Unhandled API error:", err);
  return json({ error: { code: "internal_error", message: msg || "Internal server error" } }, 500);
}

function normalizePath(reqUrl: string): string {
  const url = new URL(reqUrl);
  let path = url.pathname.replace(/^(\/functions\/v1)?\/api/, "");
  if (!path.startsWith("/")) path = `/${path}`;
  return path.length > 1 && path.endsWith("/") ? path.slice(0, -1) : path;
}

async function parseJson<T = Record<string, unknown>>(req: Request): Promise<T> {
  try {
    const text = await req.text();
    if (!text) return {} as T;
    return JSON.parse(text) as T;
  } catch {
    throw new ApiError(400, "invalid_json", "Request body must be valid JSON");
  }
}

function createUserClient(token: string): SupabaseClient {
  return createClient(SUPABASE_URL, SUPABASE_ANON_KEY, {
    global: { headers: { Authorization: `Bearer ${token}` } },
    auth: { persistSession: false, autoRefreshToken: false },
  });
}

function createAdminClient(): SupabaseClient {
  return createClient(SUPABASE_URL, SUPABASE_SERVICE_ROLE_KEY, {
    auth: { persistSession: false, autoRefreshToken: false },
  });
}

/** Keeps work running after the response is returned (Supabase edge runtime), without ever failing the request. */
function runInBackground(task: Promise<unknown>): void {
  const safe = task.catch((e) => console.error("background task failed", e));
  // deno-lint-ignore no-explicit-any
  const rt = (globalThis as any).EdgeRuntime;
  if (rt?.waitUntil) rt.waitUntil(safe);
}

async function pushChatMessage(messageId: string): Promise<void> {
  const cfg = ONESIGNAL_APP_ID && ONESIGNAL_API_KEY ? { appId: ONESIGNAL_APP_ID, apiKey: ONESIGNAL_API_KEY } : null;
  if (!cfg) return;
  const { data } = await createAdminClient().rpc("chat_push_target", { p_message_id: messageId });
  const result = await notifyChatMessage((data as ChatPushTarget | null) ?? null, cfg);
  if (result !== "sent") console.log("chat push:", result);
}

async function requireUser(req: Request): Promise<{ client: SupabaseClient; token: string; userId: string }> {
  const authHeader = req.headers.get("authorization") ?? req.headers.get("Authorization") ?? "";
  if (!authHeader.startsWith("Bearer ")) {
    throw new ApiError(401, "unauthorized", "Missing Bearer access token");
  }
  const token = authHeader.slice("Bearer ".length).trim();
  if (!token) {
    throw new ApiError(401, "unauthorized", "Empty Bearer access token");
  }
  const client = createUserClient(token);
  const { data, error } = await client.auth.getUser(token);
  if (error || !data.user) {
    throw new ApiError(401, "unauthorized", error?.message ?? "Invalid or expired access token");
  }
  return { client, token, userId: data.user.id };
}

async function callRpc<T = unknown>(
  client: SupabaseClient,
  fn: string,
  params: Record<string, unknown> = {},
): Promise<T> {
  const { data, error } = await client.rpc(fn, params);
  if (error) {
    const msg = error.message ?? "RPC failed";
    if (msg.startsWith("UNAUTHORIZED:")) throw new ApiError(401, "unauthorized", msg.slice(13).trim());
    if (msg.startsWith("FORBIDDEN:")) throw new ApiError(403, "forbidden", msg.slice(10).trim());
    if (msg.startsWith("NOT_FOUND:")) throw new ApiError(404, "not_found", msg.slice(10).trim());
    if (msg.startsWith("CONFLICT:")) throw new ApiError(409, "conflict", msg.slice(9).trim());
    if (msg.startsWith("VALIDATION:")) throw new ApiError(400, "validation_error", msg.slice(11).trim());
    if (error.code === "23505") throw new ApiError(409, "conflict", msg);
    if (error.code === "22P02") throw new ApiError(400, "validation_error", msg);
    throw new ApiError(400, "rpc_error", msg);
  }
  return data as T;
}

function isLocalEnvironment(): boolean {
  return (
    SUPABASE_URL.includes("kong") ||
    SUPABASE_URL.includes("127.0.0.1") ||
    SUPABASE_URL.includes("localhost") ||
    Deno.env.get("ALLOW_DEV_AUTH") === "true"
  );
}

// Where the emailed links land (static pages in site/coshare/, no app deep link needed).
const EMAIL_CONFIRMED_URL = "https://apps.alxayeed.com/coshare/email-confirmed/";
const PASSWORD_RESET_URL = "https://apps.alxayeed.com/coshare/reset-password/";

function rewriteSignedUrlForCaller(signedUrl: string, req: Request): string {
  if (!signedUrl.startsWith("http://kong:8000")) {
    return signedUrl;
  }
  const host = req.headers.get("x-forwarded-host") ?? req.headers.get("host");
  const proto = req.headers.get("x-forwarded-proto") ?? "http";
  if (host) {
    return signedUrl.replace("http://kong:8000", `${proto}://${host}`);
  }
  return signedUrl.replace("http://kong:8000", "http://127.0.0.1:54421");
}

async function fetchProfileForToken(accessToken: string) {
  const userClient = createUserClient(accessToken);
  return await callRpc(userClient, "get_my_profile");
}

function decodeBase64Url(input: string): string {
  const pad = input.length % 4 === 0 ? "" : "=".repeat(4 - (input.length % 4));
  const base64 = input.replace(/-/g, "+").replace(/_/g, "/") + pad;
  return atob(base64);
}

function extractJwtNonce(idToken: string): string | undefined {
  try {
    const parts = idToken.split(".");
    if (parts.length < 2) return undefined;
    const payload = JSON.parse(decodeBase64Url(parts[1])) as Record<string, unknown>;
    return typeof payload.nonce === "string" ? payload.nonce : undefined;
  } catch {
    return undefined;
  }
}

Deno.serve(async (req: Request): Promise<Response> => {
  if (req.method === "OPTIONS") {
    return new Response("ok", { headers: corsHeaders });
  }

  const url = new URL(req.url);
  const path = normalizePath(req.url);
  const method = req.method.toUpperCase();

  try {
    // Health
    if (method === "GET" && path === "/v1/health") {
      return json({ status: "ok", stage: "phase1a-supabase" });
    }

    // Auth: Google Sign-In via Credential Manager ID Token
    if (method === "POST" && path === "/v1/auth/google") {
      const body = await parseJson<{ id_token?: string; nonce?: string }>(req);
      if (!body.id_token) {
        throw new ApiError(400, "validation_error", "id_token is required");
      }
      const nonce = body.nonce ?? extractJwtNonce(body.id_token);
      const tokenRes = await fetch(`${SUPABASE_URL}/auth/v1/token?grant_type=id_token`, {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          apikey: SUPABASE_ANON_KEY,
        },
        body: JSON.stringify({
          provider: "google",
          id_token: body.id_token,
          ...(nonce ? { nonce } : {}),
        }),
      });
      const tokenData = await tokenRes.json();
      if (!tokenRes.ok) {
        throw new ApiError(
          tokenRes.status === 400 ? 401 : tokenRes.status,
          "auth_failed",
          tokenData.error_description ?? tokenData.msg ?? tokenData.message ?? "Google authentication failed",
        );
      }
      const profile = await fetchProfileForToken(tokenData.access_token);
      return json({
        access_token: tokenData.access_token,
        refresh_token: tokenData.refresh_token,
        expires_in: tokenData.expires_in ?? 3600,
        user: profile,
      });
    }

    // Auth: Local/Debug Dev Sign-In (disabled in remote production unless ALLOW_DEV_AUTH=true)
    if (method === "POST" && path === "/v1/auth/dev") {
      if (!isLocalEnvironment()) {
        throw new ApiError(404, "not_found", "Endpoint not available");
      }
      const body = await parseJson<{ email?: string; full_name?: string }>(req);
      const email = (body.email ?? "").trim().toLowerCase();
      const fullName = (body.full_name ?? "Dev Partner").trim();
      if (!email) {
        throw new ApiError(400, "validation_error", "email is required");
      }

      const admin = createAdminClient();
      const devPassword = `coshare-dev-${email}-secret-2026`;
      const { data: usersList } = await admin.auth.admin.listUsers({ page: 1, perPage: 200 });
      const existing = usersList?.users?.find((u) => u.email?.toLowerCase() === email);
      if (!existing) {
        const { error: createErr } = await admin.auth.admin.createUser({
          email,
          password: devPassword,
          email_confirm: true,
          user_metadata: { full_name: fullName, name: fullName },
        });
        if (createErr) {
          throw new ApiError(400, "dev_auth_error", createErr.message);
        }
      } else {
        await admin.auth.admin.updateUserById(existing.id, {
          password: devPassword,
          email_confirm: true,
          user_metadata: { full_name: fullName, name: fullName },
        });
      }

      const signInRes = await fetch(`${SUPABASE_URL}/auth/v1/token?grant_type=password`, {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          apikey: SUPABASE_ANON_KEY,
        },
        body: JSON.stringify({ email, password: devPassword }),
      });
      const signInData = await signInRes.json();
      if (!signInRes.ok) {
        throw new ApiError(401, "auth_failed", signInData.error_description ?? signInData.msg ?? "Dev login failed");
      }
      const profile = await fetchProfileForToken(signInData.access_token);
      return json({
        access_token: signInData.access_token,
        refresh_token: signInData.refresh_token,
        expires_in: signInData.expires_in ?? 3600,
        user: profile,
      });
    }

    // Auth: Continue as Guest (available in all environments — creates an isolated guest account with a seeded demo project)
    if (method === "POST" && path === "/v1/auth/guest") {
      const admin = createAdminClient();

      async function ensureDemoPartner(email: string, fullName: string): Promise<string> {
        const { data: existingRow } = await admin
          .from("users")
          .select("id")
          .eq("email", email)
          .maybeSingle();
        if (existingRow?.id) return existingRow.id as string;

        const partnerPassword = `CoShareDemoPartner!${crypto.randomUUID()}`;
        const { data: created, error: createErr } = await admin.auth.admin.createUser({
          email,
          password: partnerPassword,
          email_confirm: true,
          user_metadata: { full_name: fullName, name: fullName, is_demo_partner: true },
        });
        if (createErr || !created?.user?.id) {
          // Handle race condition if another guest created the demo partner simultaneously
          const { data: retryRow } = await admin
            .from("users")
            .select("id")
            .eq("email", email)
            .maybeSingle();
          if (retryRow?.id) return retryRow.id as string;
          throw new ApiError(500, "guest_setup_error", createErr?.message ?? "Failed to initialize demo partner");
        }
        return created.user.id;
      }

      const guestSuffix = crypto.randomUUID().replace(/-/g, "").slice(0, 12);
      const guestEmail = `guest-${guestSuffix}@guest.coshare.app`;
      const guestPassword = `CoShareGuest!${crypto.randomUUID()}`;
      const guestName = "Guest Explorer";

      const { data: createdGuest, error: guestErr } = await admin.auth.admin.createUser({
        email: guestEmail,
        password: guestPassword,
        email_confirm: true,
        user_metadata: { full_name: guestName, name: guestName, is_guest: true },
      });
      if (guestErr || !createdGuest?.user?.id) {
        throw new ApiError(500, "guest_setup_error", guestErr?.message ?? "Failed to create guest session");
      }

      const [partner1Id, partner2Id] = await Promise.all([
        ensureDemoPartner("nadia.demo@guest.coshare.app", "Nadia Karim"),
        ensureDemoPartner("rafiul.demo@guest.coshare.app", "Rafiul Islam"),
      ]);

      const { error: seedErr } = await admin.rpc("seed_guest_demo_project", {
        p_guest_user_id: createdGuest.user.id,
        p_partner1_id: partner1Id,
        p_partner2_id: partner2Id,
      });
      if (seedErr) {
        throw new ApiError(500, "guest_seed_error", seedErr.message ?? "Failed to seed guest demo project");
      }

      const signInRes = await fetch(`${SUPABASE_URL}/auth/v1/token?grant_type=password`, {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          apikey: SUPABASE_ANON_KEY,
        },
        body: JSON.stringify({ email: guestEmail, password: guestPassword }),
      });
      const signInData = await signInRes.json();
      if (!signInRes.ok) {
        throw new ApiError(401, "auth_failed", signInData.error_description ?? signInData.msg ?? "Guest sign-in failed");
      }
      const profile = await fetchProfileForToken(signInData.access_token);
      return json({
        access_token: signInData.access_token,
        refresh_token: signInData.refresh_token,
        expires_in: signInData.expires_in ?? 3600,
        user: profile,
      });
    }

    // Auth: Email + password (register, sign in, resend confirmation, forgot password).
    // Same Gmail through Google and through email is ONE account: Supabase links identities that share a
    // verified email. Email accounts must verify the address first (enable_confirmations on the project).
    if (method === "POST" && path === "/v1/auth/register") {
      const body = await parseJson<{ email?: string; password?: string; full_name?: string }>(req);
      const email = (body.email ?? "").trim().toLowerCase();
      const fullName = (body.full_name ?? "").trim();
      const password = body.password ?? "";
      if (!email || !email.includes("@")) throw new ApiError(400, "validation_error", "A valid email is required");
      if (!fullName) throw new ApiError(400, "validation_error", "Your name is required");
      if (password.length < 8) throw new ApiError(400, "validation_error", "Password must be at least 8 characters");
      const signUpRes = await fetch(
        `${SUPABASE_URL}/auth/v1/signup?redirect_to=${encodeURIComponent(EMAIL_CONFIRMED_URL)}`,
        {
          method: "POST",
          headers: { "Content-Type": "application/json", apikey: SUPABASE_ANON_KEY },
          body: JSON.stringify({ email, password, data: { full_name: fullName, name: fullName } }),
        },
      );
      const signUpData = await signUpRes.json();
      if (!signUpRes.ok) {
        throw new ApiError(
          signUpRes.status === 422 || signUpRes.status === 400 ? 400 : signUpRes.status,
          "register_failed",
          signUpData.msg ?? signUpData.error_description ?? signUpData.message ?? "Could not create the account",
        );
      }
      if (signUpData.access_token) {
        // Confirmation switched off (local development): signed in straight away.
        const profile = await fetchProfileForToken(signUpData.access_token);
        return json({
          access_token: signUpData.access_token,
          refresh_token: signUpData.refresh_token,
          expires_in: signUpData.expires_in ?? 3600,
          user: profile,
        }, 201);
      }
      return json({ status: "confirmation_required" }, 202);
    }

    if (method === "POST" && path === "/v1/auth/login") {
      const body = await parseJson<{ email?: string; password?: string }>(req);
      const email = (body.email ?? "").trim().toLowerCase();
      if (!email || !body.password) throw new ApiError(400, "validation_error", "Email and password are required");
      const loginRes = await fetch(`${SUPABASE_URL}/auth/v1/token?grant_type=password`, {
        method: "POST",
        headers: { "Content-Type": "application/json", apikey: SUPABASE_ANON_KEY },
        body: JSON.stringify({ email, password: body.password }),
      });
      const loginData = await loginRes.json();
      if (!loginRes.ok) {
        const code = String(loginData.error_code ?? "");
        if (code === "email_not_confirmed") {
          throw new ApiError(403, "email_not_confirmed", "Please confirm your email first. Check your inbox.");
        }
        throw new ApiError(400, "auth_failed", "Wrong email or password");
      }
      const profile = await fetchProfileForToken(loginData.access_token);
      return json({
        access_token: loginData.access_token,
        refresh_token: loginData.refresh_token,
        expires_in: loginData.expires_in ?? 3600,
        user: profile,
      });
    }

    if (method === "POST" && path === "/v1/auth/resend-confirmation") {
      const body = await parseJson<{ email?: string }>(req);
      const email = (body.email ?? "").trim().toLowerCase();
      if (!email) throw new ApiError(400, "validation_error", "email is required");
      await fetch(`${SUPABASE_URL}/auth/v1/resend?redirect_to=${encodeURIComponent(EMAIL_CONFIRMED_URL)}`, {
        method: "POST",
        headers: { "Content-Type": "application/json", apikey: SUPABASE_ANON_KEY },
        body: JSON.stringify({ type: "signup", email }),
      });
      return json(null, 204); // same answer whether or not the address exists
    }

    if (method === "POST" && path === "/v1/auth/forgot-password") {
      const body = await parseJson<{ email?: string }>(req);
      const email = (body.email ?? "").trim().toLowerCase();
      if (!email) throw new ApiError(400, "validation_error", "email is required");
      await fetch(`${SUPABASE_URL}/auth/v1/recover?redirect_to=${encodeURIComponent(PASSWORD_RESET_URL)}`, {
        method: "POST",
        headers: { "Content-Type": "application/json", apikey: SUPABASE_ANON_KEY },
        body: JSON.stringify({ email }),
      });
      return json(null, 204);
    }

    // Auth: Refresh Token
    if (method === "POST" && path === "/v1/auth/refresh") {
      const body = await parseJson<{ refresh_token?: string }>(req);
      if (!body.refresh_token) {
        throw new ApiError(400, "validation_error", "refresh_token is required");
      }
      const tokenRes = await fetch(`${SUPABASE_URL}/auth/v1/token?grant_type=refresh_token`, {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          apikey: SUPABASE_ANON_KEY,
        },
        body: JSON.stringify({ refresh_token: body.refresh_token }),
      });
      const tokenData = await tokenRes.json();
      if (!tokenRes.ok) {
        throw new ApiError(401, "unauthorized", tokenData.error_description ?? tokenData.msg ?? "Refresh token invalid");
      }
      const profile = await fetchProfileForToken(tokenData.access_token);
      return json({
        access_token: tokenData.access_token,
        refresh_token: tokenData.refresh_token,
        expires_in: tokenData.expires_in ?? 3600,
        user: profile,
      });
    }

    // Auth: Logout
    if (method === "POST" && path === "/v1/auth/logout") {
      const { token } = await requireUser(req);
      await fetch(`${SUPABASE_URL}/auth/v1/logout`, {
        method: "POST",
        headers: {
          Authorization: `Bearer ${token}`,
          apikey: SUPABASE_ANON_KEY,
        },
      });
      return json(null, 204);
    }

    // All remaining routes require an authenticated user
    const { client, userId } = await requireUser(req);

    // Users
    if (method === "GET" && path === "/v1/users/me") {
      return json(await callRpc(client, "get_my_profile"));
    }

    if (method === "PATCH" && path === "/v1/users/me") {
      const body = await parseJson<{
        full_name?: string;
        phone_country_code?: string;
        phone?: string;
        bio?: string;
        avatar_url?: string;
      }>(req);
      const updated = await callRpc(client, "update_my_profile", {
        p_full_name: body.full_name ?? null,
        p_phone_country_code: body.phone_country_code ?? null,
        p_phone: body.phone ?? null,
        p_bio: body.bio ?? null,
        p_avatar_url: body.avatar_url ?? null,
      });
      return json(updated);
    }

    if (method === "POST" && path === "/v1/users/me/tour-completed") {
      await callRpc(client, "complete_my_tour");
      return json(null, 204);
    }

    if (method === "PUT" && path === "/v1/users/me/devices") {
      const body = await parseJson<{ fcm_token?: string; platform?: string }>(req);
      if (!body.fcm_token) {
        throw new ApiError(400, "validation_error", "fcm_token is required");
      }
      await callRpc(client, "upsert_my_device", {
        p_fcm_token: body.fcm_token,
        p_platform: body.platform ?? "android",
      });
      return json(null, 204);
    }

    if (method === "DELETE" && path === "/v1/users/me") {
      await callRpc(client, "delete_my_account");
      const admin = createAdminClient();
      await admin.auth.admin.deleteUser(userId);
      return json(null, 204);
    }

    // Media Presign
    if (method === "POST" && path === "/v1/uploads/presign") {
      const body = await parseJson<{ project_id?: string; object_key?: string }>(req);
      if (!body.project_id || !body.object_key) {
        throw new ApiError(400, "validation_error", "project_id and object_key are required");
      }
      // Verify active project membership before generating signed upload URL
      await callRpc(client, "get_project_details", { p_project_id: body.project_id });

      const cleanKey = body.object_key.replace(/^\/+/, "");
      const storagePath = `${body.project_id}/${cleanKey}`;
      const admin = createAdminClient();
      const { data, error } = await admin.storage
        .from("coshare-media")
        .createSignedUploadUrl(storagePath);
      if (error || !data) {
        throw new ApiError(500, "storage_error", error?.message ?? "Failed to generate signed upload URL");
      }
      return json({
        upload_url: rewriteSignedUrlForCaller(data.signedUrl, req),
        object_key: cleanKey,
        token: data.token,
        expires_in: 7200,
      });
    }

    // Projects List & Create
    if (method === "GET" && path === "/v1/projects") {
      return json(await callRpc(client, "get_projects_overview"));
    }

    if (method === "POST" && path === "/v1/projects") {
      const body = await parseJson<{
        name?: string;
        description?: string;
        project_type?: string;
        currency?: string;
        color_hex?: string;
        cover_photo_key?: string;
        target_capital?: number | string;
        target_end_date?: string;
        partner_count?: number;
      }>(req);
      const created = await callRpc<{ id: string }>(client, "create_project", {
        p_name: body.name ?? "",
        p_description: body.description ?? null,
        p_project_type: body.project_type ?? "shared_business",
        p_currency: body.currency ?? "BDT",
        p_color_hex: body.color_hex ?? "#0891B2",
        p_cover_photo_key: body.cover_photo_key ?? null,
        p_target_capital: body.target_capital ?? null,
        p_target_end_date: body.target_end_date ?? null,
      });
      if (body.partner_count != null) {
        await callRpc(client, "update_project", { p_project_id: created.id, p_partner_count: body.partner_count });
      }
      return json(created, 201);
    }

    // Invite Preview & Join by Code
    let match = path.match(/^\/v1\/projects\/invite-preview\/([^/]+)$/);
    if (method === "GET" && match) {
      return json(await callRpc(client, "get_invite_preview", { p_invite_code: decodeURIComponent(match[1]) }));
    }

    match = path.match(/^\/v1\/projects\/join\/([^/]+)$/);
    if (method === "POST" && match) {
      return json(await callRpc(client, "join_project_by_code", { p_invite_code: decodeURIComponent(match[1]) }));
    }

    // Project Details & Update
    match = path.match(/^\/v1\/projects\/([^/]+)$/);
    if (match) {
      const projectId = match[1];
      if (method === "GET") {
        return json(await callRpc(client, "get_project_details", { p_project_id: projectId }));
      }
      if (method === "PATCH") {
        const body = await parseJson<{
          name?: string;
          description?: string;
          color_hex?: string;
          cover_photo_key?: string;
          target_capital?: number | string;
          target_end_date?: string;
          partner_count?: number;
        }>(req);
        return json(
          await callRpc(client, "update_project", {
            p_project_id: projectId,
            p_name: body.name ?? null,
            p_description: body.description ?? null,
            p_color_hex: body.color_hex ?? null,
            p_cover_photo_key: body.cover_photo_key ?? null,
            p_target_capital: body.target_capital ?? null,
            p_target_end_date: body.target_end_date ?? null,
            p_partner_count: body.partner_count ?? null,
          }),
        );
      }
    }

    // Project Invites, Transfer Ownership, Archive
    match = path.match(/^\/v1\/projects\/([^/]+)\/invites$/);
    if (method === "POST" && match) {
      const body = await parseJson<{ email?: string; refresh_code?: boolean; placeholder_seat_id?: string | null }>(req);
      return json(
        await callRpc(client, "create_project_invite", {
          p_project_id: match[1],
          p_email: body.email ?? null,
          p_refresh_code: body.refresh_code ?? false,
          p_placeholder_seat_id: body.placeholder_seat_id ?? null,
        }),
      );
    }

    match = path.match(/^\/v1\/projects\/([^/]+)\/transfer-ownership$/);
    if (method === "POST" && match) {
      const body = await parseJson<{ new_owner_user_id?: string }>(req);
      if (!body.new_owner_user_id) {
        throw new ApiError(400, "validation_error", "new_owner_user_id is required");
      }
      await callRpc(client, "transfer_ownership", {
        p_project_id: match[1],
        p_new_owner_user_id: body.new_owner_user_id,
      });
      return json(null, 204);
    }

    match = path.match(/^\/v1\/projects\/([^/]+)\/archive$/);
    if (method === "POST" && match) {
      await callRpc(client, "archive_project", { p_project_id: match[1] });
      return json(null, 204);
    }

    // Membership respond & remove/leave
    match = path.match(/^\/v1\/projects\/([^/]+)\/members\/([^/]+)\/respond$/);
    if (method === "POST" && match) {
      const body = await parseJson<{ accept?: boolean; placeholder_seat_id?: string | null }>(req);
      if (typeof body.accept !== "boolean") {
        throw new ApiError(400, "validation_error", "accept (boolean) is required");
      }
      await callRpc(client, "respond_to_membership", {
        p_project_id: match[1],
        p_member_id: match[2],
        p_accept: body.accept,
        p_placeholder_seat_id: body.placeholder_seat_id ?? null,
      });
      return json(null, 204);
    }

    match = path.match(/^\/v1\/projects\/([^/]+)\/members\/([^/]+)$/);
    if (method === "DELETE" && match) {
      await callRpc(client, "remove_or_leave_member", {
        p_project_id: match[1],
        p_member_id: match[2],
      });
      return json(null, 204);
    }

    // Roles & Member Role Assignment
    match = path.match(/^\/v1\/projects\/([^/]+)\/roles$/);
    if (method === "POST" && match) {
      const body = await parseJson<{ name?: string; permission_keys?: string[] }>(req);
      return json(
        await callRpc(client, "create_project_role", {
          p_project_id: match[1],
          p_name: body.name ?? "",
          p_permission_keys: body.permission_keys ?? [],
        }),
        201,
      );
    }

    match = path.match(/^\/v1\/projects\/([^/]+)\/roles\/([^/]+)$/);
    if (match) {
      const projectId = match[1];
      const roleId = match[2];
      if (method === "PATCH") {
        const body = await parseJson<{ name?: string | null; permission_keys?: string[] | null }>(req);
        return json(
          await callRpc(client, "update_project_role", {
            p_project_id: projectId,
            p_role_id: roleId,
            p_name: body.name ?? null,
            p_permission_keys: body.permission_keys ?? null,
          }),
        );
      }
      if (method === "DELETE") {
        const fallbackRoleId = url.searchParams.get("fallback_role_id") || null;
        await callRpc(client, "delete_project_role", {
          p_project_id: projectId,
          p_role_id: roleId,
          p_fallback_role_id: fallbackRoleId,
        });
        return json(null, 204);
      }
    }

    match = path.match(/^\/v1\/projects\/([^/]+)\/members\/([^/]+)\/role$/);
    if (method === "PATCH" && match) {
      const body = await parseJson<{ role_id?: string }>(req);
      if (!body.role_id) {
        throw new ApiError(400, "validation_error", "role_id is required");
      }
      await callRpc(client, "assign_member_role", {
        p_project_id: match[1],
        p_member_id: match[2],
        p_role_id: body.role_id,
      });
      return json(null, 204);
    }

    match = path.match(/^\/v1\/projects\/([^/]+)\/email-invites\/([^/]+)$/);
    if (method === "DELETE" && match) {
      await callRpc(client, "cancel_email_invite", {
        p_project_id: match[1],
        p_email_invite_id: match[2],
      });
      return json(null, 204);
    }

    // Photo & File Signed Download URL
    match = path.match(/^\/v1\/projects\/([^/]+)\/(?:photos|files)\/(.+)$/);
    if (method === "GET" && match) {
      const projectId = match[1];
      const objectKey = decodeURIComponent(match[2]).replace(/^\/+/, "");
      await callRpc(client, "get_project_details", { p_project_id: projectId });
      const admin = createAdminClient();
      const downloadName = url.searchParams.get("download") || undefined;
      const { data, error } = await admin.storage
        .from("coshare-media")
        .createSignedUrl(
          `${projectId}/${objectKey}`,
          300,
          downloadName ? { download: downloadName } : undefined,
        );
      if (error || !data) {
        throw new ApiError(404, "not_found", error?.message ?? "File not found");
      }
      const signed = rewriteSignedUrlForCaller(data.signedUrl, req);
      if (url.searchParams.get("redirect") === "1") {
        return new Response(null, { status: 302, headers: { ...corsHeaders, Location: signed } });
      }
      return json({ url: signed, expires_in: 300 });
    }

    // Summary
    match = path.match(/^\/v1\/projects\/([^/]+)\/summary$/);
    if (method === "GET" && match) {
      return json(await callRpc(client, "get_project_summary", { p_project_id: match[1] }));
    }

    // Capital Calls
    match = path.match(/^\/v1\/projects\/([^/]+)\/capital-calls$/);
    if (match) {
      const projectId = match[1];
      if (method === "GET") {
        return json(await callRpc(client, "get_capital_calls", { p_project_id: projectId }));
      }
      if (method === "POST") {
        const body = await parseJson<{
          title?: string;
          amount_per_member?: number | string;
          due_on?: string;
          started_on?: string;
          already_closed?: boolean;
        }>(req);
        return json(
          await callRpc(client, "create_capital_call", {
            p_project_id: projectId,
            p_title: body.title ?? "",
            p_amount_per_member: body.amount_per_member ?? 0,
            p_due_on: body.due_on ?? null,
            p_started_on: body.started_on ?? null,
            p_already_closed: body.already_closed ?? false,
          }),
          201,
        );
      }
    }

    match = path.match(/^\/v1\/projects\/([^/]+)\/capital-calls\/([^/]+)$/);
    if (match) {
      if (method === "PATCH") {
        const body = await parseJson<{ title?: string; amount_per_member?: number | string; due_on?: string | null }>(req);
        await callRpc(client, "update_capital_call", {
          p_project_id: match[1],
          p_call_id: match[2],
          p_title: body.title ?? "",
          p_amount_per_member: body.amount_per_member ?? 0,
          p_due_on: body.due_on ?? null,
        });
        return json(null, 204);
      }
      if (method === "DELETE") {
        await callRpc(client, "delete_capital_call", { p_project_id: match[1], p_call_id: match[2] });
        return json(null, 204);
      }
    }

    match = path.match(/^\/v1\/projects\/([^/]+)\/capital-calls\/([^/]+)\/close$/);
    if (method === "POST" && match) {
      const body = await parseJson<{
        resolutions?: Array<{
          member_key: string;
          is_placeholder?: boolean;
          action: "paid_on_behalf" | "not_paid";
          carry_forward?: boolean;
          amount?: number | string;
        }>;
        spend_remaining_pool?: boolean;
      }>(req);
      const res = await callRpc(client, "close_capital_call", {
        p_project_id: match[1],
        p_call_id: match[2],
        p_resolutions: Array.isArray(body.resolutions) ? body.resolutions : [],
        p_spend_remaining_pool: typeof body.spend_remaining_pool === "boolean" ? body.spend_remaining_pool : true,
      });
      return json(res ?? { status: "closed" }, 200);
    }

    // Ledger Entries List & Post
    match = path.match(/^\/v1\/projects\/([^/]+)\/entries$/);
    if (match) {
      const projectId = match[1];
      if (method === "GET") {
        const includeVoidedParam = url.searchParams.get("include_voided");
        const limitParam = url.searchParams.get("limit");
        const offsetParam = url.searchParams.get("offset");
        return json(
          await callRpc(client, "get_project_entries", {
            p_project_id: projectId,
            p_from: url.searchParams.get("from") || null,
            p_to: url.searchParams.get("to") || null,
            p_member_id: url.searchParams.get("member_id") || null,
            p_entry_type: url.searchParams.get("entry_type") || null,
            p_custody: url.searchParams.get("custody") || null,
            p_capital_call_id: url.searchParams.get("capital_call_id") || null,
            p_include_voided: includeVoidedParam === null ? true : includeVoidedParam !== "false",
            p_limit: limitParam ? Number(limitParam) : 50,
            p_offset: offsetParam ? Number(offsetParam) : 0,
          }),
        );
      }
      if (method === "POST") {
        const body = await parseJson<{
          idempotency_key?: string;
          entry_type?: string;
          custody?: string;
          amount?: number | string;
          description?: string;
          occurred_on?: string;
          client_recorded_at?: string;
          photo_key?: string;
          capital_call_id?: string;
          target_member_id?: string;
          placeholder_seat_id?: string;
        }>(req);
        if (!body.idempotency_key || !body.entry_type || body.amount === undefined || !body.description) {
          throw new ApiError(400, "validation_error", "idempotency_key, entry_type, amount, and description are required");
        }
        const res = await callRpc<{ status: string }>(client, "post_ledger_entry", {
          p_project_id: projectId,
          p_idempotency_key: body.idempotency_key,
          p_entry_type: body.entry_type,
          p_custody: body.custody ?? "vault",
          p_amount: body.amount,
          p_description: body.description,
          p_occurred_on: body.occurred_on ?? null,
          p_client_recorded_at: body.client_recorded_at ?? null,
          p_photo_key: body.photo_key ?? null,
          p_capital_call_id: body.capital_call_id ?? null,
          p_target_member_id: body.target_member_id ?? null,
          p_placeholder_seat_id: body.placeholder_seat_id ?? null,
        });
        return json(res, res.status === "held" ? 202 : 201);
      }
    }

    // Entry Detail
    match = path.match(/^\/v1\/projects\/([^/]+)\/entries\/([^/]+)$/);
    if (method === "GET" && match) {
      return json(
        await callRpc(client, "get_project_entry_detail", {
          p_project_id: match[1],
          p_entry_id: match[2],
        }),
      );
    }

    // Entry Edit & Reverse
    match = path.match(/^\/v1\/projects\/([^/]+)\/entries\/([^/]+)\/edit$/);
    if (method === "POST" && match) {
      const body = await parseJson<{
        new_idempotency_key?: string;
        entry_type?: string;
        custody?: string;
        amount?: number | string;
        description?: string;
        occurred_on?: string;
        photo_key?: string;
        capital_call_id?: string;
        target_member_id?: string;
        placeholder_seat_id?: string;
      }>(req);
      if (!body.new_idempotency_key || !body.entry_type || body.amount === undefined || !body.description || !body.occurred_on) {
        throw new ApiError(400, "validation_error", "new_idempotency_key, entry_type, amount, description, occurred_on are required");
      }
      return json(
        await callRpc(client, "edit_ledger_entry", {
          p_project_id: match[1],
          p_entry_id: match[2],
          p_new_idempotency_key: body.new_idempotency_key,
          p_entry_type: body.entry_type,
          p_custody: body.custody ?? "vault",
          p_amount: body.amount,
          p_description: body.description,
          p_occurred_on: body.occurred_on,
          p_photo_key: body.photo_key ?? null,
          p_capital_call_id: body.capital_call_id ?? null,
          p_target_member_id: body.target_member_id ?? null,
          p_placeholder_seat_id: body.placeholder_seat_id ?? null,
        }),
      );
    }

    match = path.match(/^\/v1\/projects\/([^/]+)\/entries\/([^/]+)\/reverse$/);
    if (method === "POST" && match) {
      const body = await parseJson<{ reason?: string; idempotency_key?: string }>(req);
      if (!body.reason) {
        throw new ApiError(400, "validation_error", "reason is required");
      }
      const reversalId = await callRpc<string>(client, "reverse_ledger_entry", {
        p_project_id: match[1],
        p_entry_id: match[2],
        p_reason: body.reason,
        ...(body.idempotency_key ? { p_idempotency_key: body.idempotency_key } : {}),
      });
      return json({ reversal_entry_id: reversalId });
    }

    // Held Entry Submissions
    match = path.match(/^\/v1\/projects\/([^/]+)\/entry-submissions$/);
    if (method === "GET" && match) {
      return json(await callRpc(client, "get_entry_submissions", { p_project_id: match[1] }));
    }

    match = path.match(/^\/v1\/projects\/([^/]+)\/entry-submissions\/([^/]+)\/decide$/);
    if (method === "POST" && match) {
      const body = await parseJson<{ approve?: boolean; reason?: string }>(req);
      if (typeof body.approve !== "boolean") {
        throw new ApiError(400, "validation_error", "approve (boolean) is required");
      }
      return json(
        await callRpc(client, "decide_entry_submission", {
          p_project_id: match[1],
          p_submission_id: match[2],
          p_approve: body.approve,
          p_reason: body.reason ?? null,
        }),
      );
    }

    // Audit Logs
    match = path.match(/^\/v1\/projects\/([^/]+)\/audit-logs$/);
    if (method === "GET" && match) {
      const limitParam = url.searchParams.get("limit");
      const offsetParam = url.searchParams.get("offset");
      return json(
        await callRpc(client, "get_audit_logs", {
          p_project_id: match[1],
          p_limit: limitParam ? Number(limitParam) : 50,
          p_offset: offsetParam ? Number(offsetParam) : 0,
        }),
      );
    }

    // Chat Inbox
    if (method === "GET" && path === "/v1/chat/inbox") {
      return json(await callRpc(client, "get_chat_inbox", {}));
    }

    // Chat Messages & Read Receipts
    match = path.match(/^\/v1\/projects\/([^/]+)\/messages$/);
    if (match) {
      const projectId = match[1];
      if (method === "GET") {
        const limitParam = url.searchParams.get("limit");
        return json(
          await callRpc(client, "get_project_messages", {
            p_project_id: projectId,
            p_after_id: url.searchParams.get("after") || null,
            p_limit: limitParam ? Number(limitParam) : 50,
            p_search: url.searchParams.get("q") || null,
          }),
        );
      }
      if (method === "POST") {
        const body = await parseJson<{
          content?: string;
          referenced_entry_id?: string;
          photo_key?: string;
          mentioned_user_ids?: string[];
          mentions_all?: boolean;
          reply_to_message_id?: string;
          attachment_key?: string;
          attachment_name?: string;
          attachment_mime?: string;
          attachment_size?: number;
          attachments?: Array<{
            kind: "image" | "file";
            key: string;
            name?: string | null;
            mime?: string | null;
            size?: number | null;
          }>;
        }>(req);
        const sent = await callRpc<{ id: string }>(client, "send_chat_message", {
          p_project_id: projectId,
          p_content: body.content ?? "",
          p_referenced_entry_id: body.referenced_entry_id ?? null,
          p_photo_key: body.photo_key ?? null,
          p_mentioned_user_ids: Array.isArray(body.mentioned_user_ids) ? body.mentioned_user_ids : [],
          p_mentions_all: Boolean(body.mentions_all),
          p_reply_to_message_id: body.reply_to_message_id ?? null,
          p_attachment_key: body.attachment_key ?? null,
          p_attachment_name: body.attachment_name ?? null,
          p_attachment_mime: body.attachment_mime ?? null,
          p_attachment_size: typeof body.attachment_size === "number" ? body.attachment_size : null,
          p_attachments: Array.isArray(body.attachments) ? body.attachments : [],
        });
        // Tell the other partners. Runs after the reply is on its way and can never fail the send.
        runInBackground(pushChatMessage(sent.id));
        return json(sent, 201);
      }
    }

    match = path.match(/^\/v1\/projects\/([^/]+)\/messages\/([^/]+)\/bookmark$/);
    if (method === "POST" && match) {
      return json(
        await callRpc(client, "toggle_bookmark_message", {
          p_project_id: match[1],
          p_message_id: match[2],
        }),
      );
    }

    match = path.match(/^\/v1\/projects\/([^/]+)\/messages\/([^/]+)\/pin$/);
    if (method === "POST" && match) {
      return json(
        await callRpc(client, "toggle_pin_message", {
          p_project_id: match[1],
          p_message_id: match[2],
        }),
      );
    }

    match = path.match(/^\/v1\/projects\/([^/]+)\/messages\/([^/]+)\/reactions$/);
    if (method === "POST" && match) {
      const body = await parseJson<{ emoji?: string }>(req);
      if (!body.emoji || !body.emoji.trim()) {
        throw new ApiError(400, "validation_error", "emoji is required");
      }
      return json(
        await callRpc(client, "toggle_message_reaction", {
          p_project_id: match[1],
          p_message_id: match[2],
          p_emoji: body.emoji.trim(),
        }),
      );
    }

    match = path.match(/^\/v1\/projects\/([^/]+)\/messages\/read$/);
    if (method === "POST" && match) {
      const body = await parseJson<{ last_read_message_id?: string }>(req);
      if (!body.last_read_message_id) {
        throw new ApiError(400, "validation_error", "last_read_message_id is required");
      }
      await callRpc(client, "mark_messages_read", {
        p_project_id: match[1],
        p_last_read_message_id: body.last_read_message_id,
      });
      return json(null, 204);
    }

    match = path.match(/^\/v1\/projects\/([^/]+)\/messages\/delivered$/);
    if (method === "POST" && match) {
      const body = await parseJson<{ last_delivered_message_id?: string }>(req);
      if (!body.last_delivered_message_id) {
        throw new ApiError(400, "validation_error", "last_delivered_message_id is required");
      }
      await callRpc(client, "mark_messages_delivered", {
        p_project_id: match[1],
        p_last_delivered_message_id: body.last_delivered_message_id,
      });
      return json(null, 204);
    }

    throw new ApiError(404, "not_found", `Route not found: ${method} ${path}`);
  } catch (err) {
    return errorResponse(err);
  }
});
