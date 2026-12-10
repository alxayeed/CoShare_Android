// Shrinks old chat photos to small thumbnails, in place. Receipt photos are never touched (the
// database function skips any photo that is also attached to a ledger entry).
//
// Call it from any scheduler (Cloudflare cron, GitHub Actions, a plain cron job):
//   POST /functions/v1/archive-photos   header: x-archive-secret: <ARCHIVE_SECRET>
//   body (all optional): { "older_than_days": 30, "limit": 20, "dry_run": false }
//
// Needs the secrets ARCHIVE_SECRET plus the usual SUPABASE_URL / SUPABASE_SERVICE_ROLE_KEY.
import { createClient } from "npm:@supabase/supabase-js@2";
import { Image } from "https://deno.land/x/imagescript@1.3.0/mod.ts";
import { type ObjectStore, supabaseObjectStore } from "./object_store.ts";

const SUPABASE_URL = Deno.env.get("SUPABASE_URL") ?? "";
const SERVICE_ROLE_KEY = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "";
const ARCHIVE_SECRET = Deno.env.get("ARCHIVE_SECRET") ?? "";
const BUCKET = "coshare-media";
const THUMB_WIDTH = 320;
const THUMB_QUALITY = 60;

type Due = { message_id: string; project_id: string; photo_key: string };

async function makeThumbnail(bytes: Uint8Array): Promise<Uint8Array> {
  const image = await Image.decode(bytes);
  if (image.width > THUMB_WIDTH) image.resize(THUMB_WIDTH, Image.RESIZE_AUTO);
  return await image.encodeJPEG(THUMB_QUALITY);
}

export async function archiveOne(store: ObjectStore, due: Due): Promise<{ before: number; after: number }> {
  const path = `${due.project_id}/${due.photo_key}`;
  const original = await store.download(path);
  const thumb = await makeThumbnail(original);
  // Never replace a photo with something larger (already tiny originals).
  if (thumb.length >= original.length) return { before: original.length, after: original.length };
  await store.overwrite(path, thumb, "image/jpeg");
  return { before: original.length, after: thumb.length };
}

function reply(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), { status, headers: { "Content-Type": "application/json" } });
}

Deno.serve(async (req) => {
  if (req.method !== "POST") return reply({ error: "method_not_allowed" }, 405);
  if (!ARCHIVE_SECRET || req.headers.get("x-archive-secret") !== ARCHIVE_SECRET) {
    return reply({ error: "unauthorized" }, 401);
  }
  const body = await req.json().catch(() => ({}));
  const olderThanDays = Number(body.older_than_days ?? 30);
  const limit = Math.min(Number(body.limit ?? 20), 100);
  const dryRun = body.dry_run === true;

  const db = createClient(SUPABASE_URL, SERVICE_ROLE_KEY, { auth: { persistSession: false } });
  const { data, error } = await db.rpc("photos_due_for_archive", {
    p_older_than_days: olderThanDays,
    p_limit: limit,
  });
  if (error) return reply({ error: "query_failed", message: error.message }, 500);
  const due = (data ?? []) as Due[];
  if (dryRun) return reply({ dry_run: true, due: due.length, photos: due });

  const store = supabaseObjectStore(SUPABASE_URL, SERVICE_ROLE_KEY, BUCKET);
  let archived = 0;
  let savedBytes = 0;
  const failures: { message_id: string; message: string }[] = [];
  for (const item of due) {
    try {
      const { before, after } = await archiveOne(store, item);
      await db.rpc("mark_photo_archived", { p_message_id: item.message_id });
      archived += 1;
      savedBytes += before - after;
    } catch (e) {
      failures.push({ message_id: item.message_id, message: e instanceof Error ? e.message : String(e) });
    }
  }
  return reply({ checked: due.length, archived, saved_bytes: savedBytes, failures });
});
