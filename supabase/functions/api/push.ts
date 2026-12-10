// Push notifications through OneSignal. Everything here is plain TypeScript (no Supabase code), so it
// moves unchanged to the Rust backend's logic or any other host. Sending is best effort: a failed push must
// never fail the action that caused it.

export type ChatPushTarget = {
  message_id: string;
  project_id: string;
  project_name: string;
  sender_id: string;
  sender_name: string;
  content: string;
  has_photo: boolean;
  recipient_ids: string[];
};

export type OneSignalConfig = { appId: string; apiKey: string };

const MAX_BODY_CHARS = 140;

/** "Name: message", shortened. A photo-only message reads "Name sent a photo". */
export function chatPushBody(t: Pick<ChatPushTarget, "sender_name" | "content" | "has_photo">): string {
  const text = t.content.trim().replace(/\s+/g, " ");
  if (!text) return `${t.sender_name} sent a photo`;
  const cut = text.length > MAX_BODY_CHARS ? `${text.slice(0, MAX_BODY_CHARS - 1).trimEnd()}…` : text;
  return `${t.sender_name}: ${cut}`;
}

/** The OneSignal "create notification" request for one chat message. null when nobody needs telling. */
export function buildChatPush(t: ChatPushTarget, appId: string): Record<string, unknown> | null {
  const recipients = (t.recipient_ids ?? []).filter((id) => id && id !== t.sender_id);
  if (recipients.length === 0) return null;
  return {
    app_id: appId,
    target_channel: "push",
    // People, not devices: the app signs each user in to OneSignal with their CoShare user id.
    include_aliases: { external_id: recipients },
    headings: { en: t.project_name },
    contents: { en: chatPushBody(t) },
    // Read by the app to open the right chat when the notification is tapped.
    data: { type: "chat", project_id: t.project_id, message_id: t.message_id },
    // Several messages from one project stack in one group instead of flooding the shade.
    android_group: t.project_id,
    ttl: 60 * 60 * 24,
    priority: 10,
  };
}

export async function sendOneSignal(
  payload: Record<string, unknown>,
  cfg: OneSignalConfig,
  fetchImpl: typeof fetch = fetch,
): Promise<{ ok: boolean; status: number; body: string }> {
  const res = await fetchImpl("https://api.onesignal.com/notifications?c=push", {
    method: "POST",
    headers: { "Content-Type": "application/json; charset=utf-8", Authorization: `Key ${cfg.apiKey}` },
    body: JSON.stringify(payload),
  });
  return { ok: res.ok, status: res.status, body: (await res.text()).slice(0, 300) };
}

/** Builds and sends the chat push. Returns what happened; never throws. */
export async function notifyChatMessage(
  t: ChatPushTarget | null,
  cfg: OneSignalConfig | null,
  fetchImpl: typeof fetch = fetch,
): Promise<string> {
  try {
    if (!cfg) return "push disabled (OneSignal not configured)";
    if (!t) return "no message found";
    const payload = buildChatPush(t, cfg.appId);
    if (!payload) return "no recipients";
    const r = await sendOneSignal(payload, cfg, fetchImpl);
    return r.ok ? "sent" : `OneSignal error ${r.status}: ${r.body}`;
  } catch (e) {
    return `push failed: ${e instanceof Error ? e.message : String(e)}`;
  }
}
