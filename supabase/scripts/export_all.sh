#!/usr/bin/env bash
# Full export of everything CoShare keeps in Supabase, in formats any other provider can import:
#   data/schema.sql   - table definitions, functions, indexes (public schema)
#   data/data.sql     - every row of the public schema
#   data/auth_users.csv, auth_identities.csv - the login records (keep the same user ids!)
#   media/<project>/<file> - every photo, under the same path the database refers to
#
# Usage (needs pg_dump, psql, curl):
#   DB_URL='postgresql://postgres:<password>@<host>:<port>/postgres' \
#   SUPABASE_URL='https://<project-ref>.supabase.co' \
#   SERVICE_ROLE_KEY='<service role key>' \
#   supabase/scripts/export_all.sh [output-dir]
#
# Safe to run any time: it only reads. Re-run before and after a move to catch the newest files.
set -euo pipefail

: "${DB_URL:?set DB_URL}" "${SUPABASE_URL:?set SUPABASE_URL}" "${SERVICE_ROLE_KEY:?set SERVICE_ROLE_KEY}"
OUT="${1:-export-$(date +%Y%m%d-%H%M%S)}"
BUCKET="${BUCKET:-coshare-media}"
mkdir -p "$OUT/data" "$OUT/media"

echo "== Database"
pg_dump "$DB_URL" --schema=public --schema-only --no-owner --no-privileges -f "$OUT/data/schema.sql"
pg_dump "$DB_URL" --schema=public --data-only --disable-triggers --no-owner --no-privileges -f "$OUT/data/data.sql"
psql "$DB_URL" -c "\copy (select * from auth.users) to '$OUT/data/auth_users.csv' csv header"
psql "$DB_URL" -c "\copy (select * from auth.identities) to '$OUT/data/auth_identities.csv' csv header"

echo "== Photos"
count=0
failed=0
while IFS= read -r name; do
  [ -z "$name" ] && continue
  dest="$OUT/media/$name"
  mkdir -p "$(dirname "$dest")"
  if [ -s "$dest" ]; then continue; fi   # already copied by an earlier run
  if curl -sf -H "Authorization: Bearer $SERVICE_ROLE_KEY" -o "$dest" \
      "$SUPABASE_URL/storage/v1/object/$BUCKET/$name"; then
    count=$((count + 1))
  else
    failed=$((failed + 1)); rm -f "$dest"; echo "failed: $name" >&2
  fi
done < <(psql "$DB_URL" -At -c "select name from storage.objects where bucket_id = '$BUCKET' order by name")

echo "Done: $count photos copied, $failed failed. Output in $OUT"
[ "$failed" -eq 0 ]
