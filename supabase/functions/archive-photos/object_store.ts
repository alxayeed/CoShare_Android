// The only file in the archive job that knows where photos live. To move storage (for example to
// Cloudflare R2), replace this implementation with one that uses the S3 API; nothing else changes.
import { createClient } from "npm:@supabase/supabase-js@2";

export interface ObjectStore {
  download(path: string): Promise<Uint8Array>;
  /** Replaces the object at [path] in place, keeping its name. */
  overwrite(path: string, bytes: Uint8Array, contentType: string): Promise<void>;
}

export function supabaseObjectStore(url: string, serviceRoleKey: string, bucket: string): ObjectStore {
  const admin = createClient(url, serviceRoleKey, { auth: { persistSession: false } });
  return {
    async download(path) {
      const { data, error } = await admin.storage.from(bucket).download(path);
      if (error || !data) throw new Error(`download ${path}: ${error?.message ?? "no data"}`);
      return new Uint8Array(await data.arrayBuffer());
    },
    async overwrite(path, bytes, contentType) {
      const { error } = await admin.storage.from(bucket).upload(path, bytes, { contentType, upsert: true });
      if (error) throw new Error(`upload ${path}: ${error.message}`);
    },
  };
}
