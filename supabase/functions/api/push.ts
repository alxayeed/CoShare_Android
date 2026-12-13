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
  attachment_name?: string | null;
  recipient_ids: string[];
  mentioned_user_ids?: string[];
  mentions_all?: boolean;
};

export type OneSignalConfig = { appId: string; apiKey: string };

const MAX_BODY_CHARS = 140;

/**
 * Formats push text:
 * - Normal: "Name: message" (or "Name sent a photo")
 * - Mention: "Name mentioned you: message" / "Name mentioned everyone: message"
 */
export function chatPushBody(
  t: Pick<ChatPushTarget, "sender_name" | "content" | "has_photo" | "attachment_name" | "mentions_all">,
  isMention = false,
): string {
  const text = t.content.trim().replace(/\s+/g, " ");
  if (isMention) {
    const target = t.mentions_all ? "everyone" : "you";
    if (!text) {
      if (t.attachment_name) return `${t.sender_name} mentioned ${target} in a file: ${t.attachment_name}`;
      return `${t.sender_name} mentioned ${target} in a photo`;
    }
    const cut = text.length > MAX_BODY_CHARS ? `${text.slice(0, MAX_BODY_CHARS - 1).trimEnd()}…` : text;
    return `${t.sender_name} mentioned ${target}: ${cut}`;
  }
  if (!text) {
    if (t.attachment_name) return `${t.sender_name} sent a file: ${t.attachment_name}`;
    return `${t.sender_name} sent a photo`;
  }
  const cut = text.length > MAX_BODY_CHARS ? `${text.slice(0, MAX_BODY_CHARS - 1).trimEnd()}…` : text;
  return `${t.sender_name}: ${cut}`;
}

function createPayload(
  t: ChatPushTarget,
  appId: string,
  recipients: string[],
  isMention: boolean,
): Record<string, unknown> {
  return {
    app_id: appId,
    target_channel: "push",
    // People, not devices: the app signs each user in to OneSignal with their CoShare user id.
    include_aliases: { external_id: recipients },
    headings: { en: t.project_name },
    contents: { en: chatPushBody(t, isMention) },
    // Read by the app to open the right chat when the notification is tapped.
    data: {
      type: "chat",
      project_id: t.project_id,
      message_id: t.message_id,
      is_mention: isMention,
    },
    // Several messages from one project stack in one group instead of flooding the shade.
    android_group: t.project_id,
    ttl: 60 * 60 * 24,
    priority: 10,
  };
}

/**
 * Splits recipients into mentioned vs regular partners so mentioned users receive a Telegram-style
 * "mentioned you / everyone" notification while other partners receive the standard message push.
 */
export function buildChatPushPayloads(t: ChatPushTarget, appId: string): Record<string, unknown>[] {
  const recipients = (t.recipient_ids ?? []).filter((id) => id && id !== t.sender_id);
  if (recipients.length === 0) return [];

  const mentionedSet = new Set(
    (t.mentioned_user_ids ?? []).filter((id) => id && id !== t.sender_id),
  );
  const mentionedRecipients = t.mentions_all
    ? recipients
    : recipients.filter((id) => mentionedSet.has(id));
  const mentionedLookup = new Set(mentionedRecipients);
  const regularRecipients = recipients.filter((id) => !mentionedLookup.has(id));

  const payloads: Record<string, unknown>[] = [];
  if (mentionedRecipients.length > 0) {
    payloads.push(createPayload(t, appId, mentionedRecipients, true));
  }
  if (regularRecipients.length > 0) {
    payloads.push(createPayload(t, appId, regularRecipients, false));
  }
  return payloads;
}

/** The primary OneSignal request for one chat message. null when nobody needs telling. */
export function buildChatPush(t: ChatPushTarget, appId: string): Record<string, unknown> | null {
  return buildChatPushPayloads(t, appId)[0] ?? null;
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
    const payloads = buildChatPushPayloads(t, cfg.appId);
    if (payloads.length === 0) return "no recipients";
    const errors: string[] = [];
    for (const payload of payloads) {
      const r = await sendOneSignal(payload, cfg, fetchImpl);
      if (!r.ok) {
        errors.push(`OneSignal error ${r.status}: ${r.body}`);
      }
    }
    return errors.length === 0 ? "sent" : errors.join("; ");
  } catch (e) {
    return `push failed: ${e instanceof Error ? e.message : String(e)}`;
  }
}
