// Run with: node --experimental-strip-types --test supabase/functions/api/push_test.ts
import test from "node:test";
import assert from "node:assert/strict";
import { buildChatPush, buildChatPushPayloads, chatPushBody, notifyChatMessage } from "./push.ts";

const target = {
  message_id: "m1", project_id: "p1", project_name: "Latiraj Batch 1", sender_id: "u1",
  sender_name: "abid", content: "  hello   there ", has_photo: false, recipient_ids: ["u1", "u2", "u3"],
};

test("body is 'Name: text' with spaces tidied", () => {
  assert.equal(chatPushBody(target), "abid: hello there");
});
test("mention body formats user and everyone mentions", () => {
  assert.equal(chatPushBody(target, true), "abid mentioned you: hello there");
  assert.equal(chatPushBody({ ...target, mentions_all: true }, true), "abid mentioned everyone: hello there");
  assert.equal(chatPushBody({ ...target, content: "", has_photo: true }, true), "abid mentioned you in a photo");
});
test("photo-only message", () => {
  assert.equal(chatPushBody({ ...target, content: "", has_photo: true }), "abid sent a photo");
});
test("long text is cut with an ellipsis", () => {
  const b = chatPushBody({ ...target, content: "x".repeat(300) });
  assert.ok(b.length <= "abid: ".length + 140);
  assert.ok(b.endsWith("…"));
});
test("sender is never a recipient", () => {
  const p = buildChatPush(target, "app")!;
  assert.deepEqual((p.include_aliases as any).external_id, ["u2", "u3"]);
  assert.deepEqual(p.data, { type: "chat", project_id: "p1", message_id: "m1", is_mention: false });
  assert.equal(p.android_group, "p1");
});
test("splits mentioned and regular recipients into separate payloads", () => {
  const payloads = buildChatPushPayloads({ ...target, mentioned_user_ids: ["u1", "u2"] }, "app");
  assert.equal(payloads.length, 2);
  assert.deepEqual((payloads[0].include_aliases as any).external_id, ["u2"]);
  assert.equal((payloads[0].contents as any).en, "abid mentioned you: hello there");
  assert.equal((payloads[0].data as any).is_mention, true);
  assert.deepEqual((payloads[1].include_aliases as any).external_id, ["u3"]);
  assert.equal((payloads[1].contents as any).en, "abid: hello there");
  assert.equal((payloads[1].data as any).is_mention, false);
});
test("@all sends mentioned everyone push to all recipients except sender", () => {
  const payloads = buildChatPushPayloads({ ...target, mentions_all: true }, "app");
  assert.equal(payloads.length, 1);
  assert.deepEqual((payloads[0].include_aliases as any).external_id, ["u2", "u3"]);
  assert.equal((payloads[0].contents as any).en, "abid mentioned everyone: hello there");
  assert.equal((payloads[0].data as any).is_mention, true);
});
test("nobody to tell means no request", async () => {
  assert.equal(buildChatPush({ ...target, recipient_ids: ["u1"] }, "app"), null);
  let called = false;
  const r = await notifyChatMessage({ ...target, recipient_ids: [] }, { appId: "a", apiKey: "k" }, (async () => { called = true; return new Response("{}"); }) as any);
  assert.equal(r, "no recipients");
  assert.equal(called, false);
});
test("not configured is a quiet no-op", async () => {
  assert.equal(await notifyChatMessage(target, null), "push disabled (OneSignal not configured)");
});
test("sends the right request", async () => {
  let seen: any;
  const r = await notifyChatMessage(target, { appId: "APP", apiKey: "SECRET" }, (async (url: string, init: any) => {
    seen = { url, init }; return new Response('{"id":"x"}', { status: 200 });
  }) as any);
  assert.equal(r, "sent");
  assert.equal(seen.url, "https://api.onesignal.com/notifications?c=push");
  assert.equal(seen.init.headers.Authorization, "Key SECRET");
  assert.equal(JSON.parse(seen.init.body).app_id, "APP");
});
test("a failing service never throws", async () => {
  const bad = await notifyChatMessage(target, { appId: "a", apiKey: "k" }, (async () => new Response("nope", { status: 400 })) as any);
  assert.match(bad, /OneSignal error 400/);
  const boom = await notifyChatMessage(target, { appId: "a", apiKey: "k" }, (async () => { throw new Error("offline"); }) as any);
  assert.match(boom, /push failed: offline/);
});
