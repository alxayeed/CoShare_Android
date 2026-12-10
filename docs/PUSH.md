# Push notifications (OneSignal)

Chat messages notify the other partners. More events (entries, invites, held entries, rounds) reuse the same
pieces: add a SQL function like `chat_push_target`, a `build...Push` in `supabase/functions/api/push.ts`, and a call
next to the action in `functions/api/index.ts`.

## How it works
1. The app signs the user in to OneSignal with their CoShare user id (`OneSignal.login`), so one person gets every
   phone they use. Sign-out calls `OneSignal.logout`. The Settings Push switch opts the phone in or out.
2. When a chat message is sent, the `api` function calls SQL `chat_push_target` (active members except the sender)
   and asks OneSignal to notify those user ids. This runs after the reply is returned and can never fail the send.
3. The notification carries `type=chat` and `project_id`. Tapping it opens that chat through
   `NotificationDeepLinkParser` (the same code any other notification type uses).
4. If that chat is open on screen, its notification is not shown (`ActiveChat`).
Without an app id the SDK is not started and nothing is sent, so builds and tests work without push.

## One-time setup (needs your accounts)
1. **Firebase:** Project settings > Service accounts > Generate new private key (a JSON file). Keep it out of git.
2. **OneSignal:** create an app, platform Google Android (FCM). Upload the Firebase JSON; choose "Native Android".
3. **App id:** copy the OneSignal App ID into `local.properties` as `COSHARE_ONESIGNAL_APP_ID=...` (it is public).
4. **REST API key:** OneSignal > Settings > Keys & IDs. Store it as a function secret, never in git:
   ```bash
   npx supabase secrets set ONESIGNAL_APP_ID=<app id> ONESIGNAL_API_KEY=<rest api key> --project-ref zwsphynnizostjffgmio
   ```
5. **Database and function:** apply `supabase/migrations/202612120001_chat_push_support.sql`, then redeploy `api`.
6. Rebuild the app (the app id is baked into the build) and install it.

## Checks
- Server logic: `node --experimental-strip-types --test supabase/functions/api/push_test.ts`
- Real phone: two accounts in one project, sender types a message, the other phone (app closed) shows
  "<project>" / "<sender>: <text>"; tapping opens that chat; with the chat open nothing pops up.
- Privacy: the policy and Data safety form already mention OneSignal. Update them if the payload changes.
