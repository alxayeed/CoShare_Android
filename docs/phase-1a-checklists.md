# Phase 1A: non-blocking checklists

Things we have decided **not** to block the first Play Internal testing upload on. Tick them off as
they are checked or built. Anything here that turns out to be broken becomes a bug, not a launch gate.

Last updated: 2026-12-10.

---

## 1. Needs a check on a real phone

Tick when seen working. "Two phones" items need a second signed-in person.

### New in build 3 (check on a real phone)
- [ ] **Tour**: Settings, "Take the tour" opens the welcome card; Start, Next, Back, Skip and Finish all respond through the 10 steps; highlights sit evenly around each control; the explanation card is clearly different from the content.
- [ ] **Tour first run**: a signed-in account that has not seen it gets the welcome card once; it does not come back after Skip or Finish.
- [ ] **Message info**: tap your own sent / delivered / seen message; the dialog shows sent time, "Seen by" and "Delivered to".
- [ ] **Unread chat badge**: with an unread partner message, the chat button on the project screen shows a red count; it clears after reading everything.
- [ ] **Open at first unread**: the chat opens at a "N new messages" divider (not at the bottom); the jump-to-latest arrow appears when not at the bottom and shows how many are below; messages are marked read only once the bottom is reached.
- [ ] **Chat photo** shows after the chat has been open 5+ minutes and after scrolling away and back; it still shows on the signed release build.
- [ ] **Sign-in on a sideloaded release build** needs the upload-key SHA-1 registered as an Android OAuth client (Play installs are fine).
- [ ] Partners on build 2 never send Seen / Delivered receipts; confirm they appear once those partners update to build 3.

### Photo archive (server)
- [x] Chat photos older than 30 days are shrunk to thumbnails monthly; receipts are kept at full quality. Deployed 2026-12-10, results in `photo_archive_runs`.
- [ ] After about a month, read `select * from photo_archive_runs order by started_at desc;` and confirm a real run shrank old photos.
- [ ] Tighten the bucket limit from 10 MB to 2 MB once every tester has build 3.
- [ ] Moving off Supabase: see `docs/MIGRATION.md`; keep it updated.

### Chat and message delivery (two phones)
- [ ] **Sent**: send a message; the caption reads *Sent* with a single tick.
- [ ] **Delivered**: the second person opens the project dashboard only (not Chat); the sender's caption becomes *Delivered* once **every** other active partner has fetched it.
- [ ] **Seen**: the second person opens Chat; the sender sees *Seen by <name>* update live, without refreshing.
- [ ] **Older message**: the second person reads a message that was already delivered; the sender's *older* message also flips to Seen, not just the newest.
- [ ] Three or more partners: *Delivered* only appears when all partners have received it; *Seen* names whoever has read it.
- [ ] Reconnect: turn Wi-Fi off and on during a chat; messages catch up and receipts settle.

### Keyboard and forms
- [ ] Chat: tap the message box; the screen does **not** jump to the top and the box sits just above the keyboard.
- [ ] Collection round form: tap Title, then Amount, then back; the sheet does not re-open or move; fields stay above the keyboard.
- [ ] Join with a Code sheet.
- [ ] Add Entry (amount, note) with the keyboard open; the Record Money button stays reachable.
- [ ] Create / Edit Project, Project Details (invite email), Settings (edit profile), Cancel This Entry reason.
- [ ] Open a choice sheet (filters, source picker) while the keyboard is up; it does not jump.

### Collection rounds
- [ ] Create a round of 10,000. Tapping the round card opens the details sheet.
- [ ] One partner pays 12,000 and another 8,000; create a second round. The first partner is asked for 8,000 and the second for 12,000, with "from earlier rounds" / "extra" notes.
- [ ] Settle the 2,000 in cash between them with *Record Settlement*; both now show the correct amount for the next round.
- [ ] Close Round from the details sheet (organizer only).
- [ ] The Summary list shows only each partner's total contribution (no ahead/behind wording).

### Photos
- [ ] Add Entry: take a receipt photo with the camera; thumbnail shows; entry saves; Entry Details shows the photo.
- [ ] Add Entry: choose a receipt photo from the gallery.
- [ ] Chat: attach a photo (camera and gallery), with and without text; the bubble shows the photo for sender and receiver.
- [ ] Rotate the phone while the camera app is open; the photo is still attached afterwards.

### Entries and offline
- [ ] Record an entry with airplane mode on; it shows as waiting, then syncs once back online.
- [ ] Entry with a receipt photo recorded offline uploads the photo first, then posts.
- [ ] Held entries: a removed partner's offline entry appears for the Owner to approve or decline.
- [ ] Edit an entry (it is replaced; the old one shows as *Cancelled*) and Cancel This Entry (reason required).
- [ ] Plain-language wording on Entry Details ("What happened"), no accounting terms anywhere.

### Accounts, invites, settings
- [ ] Join via invite link / code; Organizer approves; the partner appears.
- [ ] In-app email invite with the preview screen.
- [ ] Account deletion: the account is anonymised, the user is signed out, shared projects keep working.
- [ ] Theme default is System on a fresh install; Light/Dark choice sticks; font size scales without clipping.
- [ ] Biometric app lock.
- [ ] Notification permission prompt appears **once** after first sign-in on Android 13+.
- [ ] Force-stop the app mid-way through a screen: it reopens on the same screen; a half-typed new entry (amount / note) is restored.
- [ ] Chat style options (Blended, Bubbles, Thread): confirm they still apply after chat moved to the floating button.

---

## 2. Push notifications (deferred)

Not part of the first test build. Plan: try **OneSignal** instead of the raw FCM sender.

- [ ] Decide OneSignal vs Firebase FCM HTTP v1 (current client code registers an FCM token; the server never sends).
- [ ] Map each user to the provider (OneSignal external user id, or keep `user_devices` tokens).
- [ ] Server trigger on: new chat message, new ledger entry, invite / join request / approval, held entry, reversal, new collection round.
- [ ] Deep links already exist for: chat, entry, capital call / settlement / summary, feed / held submission, invite. Confirm each opens the right screen.
- [ ] Delivery receipts today only record "Delivered" when the app fetches messages (chat or dashboard). With push, mark delivered on push receipt too.
- [ ] Respect the in-app Push Notifications toggle in Settings.
- [ ] Android 13+ permission flow already requests once after sign-in; verify the grant works end to end.

---

## 3. Known small gaps (accepted for now)

- If a **release-only crash** appears (works in debug, crashes from Play): it is almost always R8 removing or renaming something. Check the crash in Play Console, add a `-keep` rule in `app/proguard-rules.pro`, or as a quick escape set `isMinifyEnabled = false` for the release build and ship a new `versionCode`.

- [x] **Pay Due** prefills the amount (done in build 3).
- [x] Chat photos open full screen with pinch zoom (done in build 3).
- [ ] Chat photo files stay in app storage after sending (small cleanup job).
- [ ] No automated test for the round calculation SQL (verified by hand in the database).
- [ ] Extra capital paid into a round cannot be taken back out of the vault in Phase 1 (only settled between partners).
- [ ] A late joiner owes only rounds created after joining (no catch-up); profit is capital-weighted.
- [x] R8 shrinking is on for release builds (`app/proguard-rules.pro`). Smoke-tested on an emulator (starts, onboarding, Google sign-in library). Still check every screen on the Play build; if something crashes only in the release build, suspect a missing keep rule and see below.
- [ ] Banner / heads-up notifications from the app can cover the top bar while testing (system behaviour).

---

## 4. Operations and housekeeping

- [ ] Supabase free tier pauses an inactive project; decide on a keep-alive ping or accept it for testing.
- [ ] Clear or keep the seeded demo data in the hosted project before outside testers join.
- [ ] Setup note (`SETUP.md`) for new machines: client-secret files, `supabase/.env`, `local.properties`.
- [x] Repos have a GitHub remote; all local branches are pushed (2026-12-10).
- [ ] Web portal doc tracked separately; `docs/mockups/coshare_web_portal_mockup.html` is the starting point.
- [ ] A cleaner `prod` flavor (the tester build is currently labelled "CoShare UAT").
- [ ] Crash reporting (none today). Play Console reads crashes from testers; the R8 mapping file is included in the bundle automatically.
- [ ] Check native libraries are 16 KB page-size aligned.
- [ ] Bangla (and other language) strings; decide before wider rollout.
- [ ] Later personas (see blueprint 1.3) get their own wording and accounting screens keyed by `project_type`.

---

## Part 2: after build 3 is uploaded and verified

Work we agreed to do next, in this order:

- [ ] **Push notifications** (try OneSignal). Also hide or label the Push toggle and delay the permission prompt until push exists.
- [ ] **Privacy policy page** and **account deletion page** (public URLs Play requires for closed testing and production).
- [ ] **Data safety form** and **content rating** in Play Console. Target audience and app access notes.
- [x] **"Take a tour"** is built (see below) and replayable from Profile & Settings. Still to verify on the Play build.
- [ ] Store listing polish: retake screenshots after build 3, check Play accepts the 786 x 1600 size, optional tablet screenshots.
- [ ] Items from the sections above that testers turn up.

### Onboarding today (what it does)

- Before sign-in there is no account to attach anything to, so the intro slides are tracked **per install**:
  they show on a fresh install until the first successful sign-in, then never again on that install (even after
  sign-out; returning users get "Welcome back"). A reinstall or clearing app data shows them again, and a
  second Google account on the same phone does not see them again.
- Leaving the app on the sign-in slide without signing in shows the slides again next launch.
- Fixed in build 3: one consistent [Back] dots [Next] row on every slide, small Back/Next buttons, Skip only
  before the last slide, and swiping works (the pager no longer fights the finger).

### Proposed: "Take a tour" (needs your OK on the mockup)

Mockup: `docs/mockups/coshare_mvp_mockup.html`, screen **1b. Take a Tour (after first sign-in)**. Open it in a
browser (it loads its styling from the internet) and step through it.

- Shown **once per account**, right after a **new account's first sign-in** (not on every app open), and
  replayable from Profile & Settings, "Take the tour".
- Remembered on the **server** against the account (for example a `tour_completed_at` on the user), so it
  follows the person across phones and never repeats after a reinstall.
- **Ten steps** (spotlight on one control, short tip, small Back / Next, Skip tour): the `+` button, a project
  card, Feed filters, totals with Memo | Cards, Record Money, Project Cash, who has put in what, collection
  rounds, chat, and Details (invite code and partners). Welcome card first, "You're all set" last.
- **Sample data, never the user's data:** each step is drawn on built-in sample screens (sample project,
  entries, partners, chat). A new account with no projects sees a full, realistic screen, not an empty or
  loading one, and the tour never reads or writes real data.
- **Highlights are exact:** in the real app the spotlight is measured from the target view's bounds at runtime,
  so it lines up on every phone size, font size and language.
- **Intro slides stay** (short, before sign-in, skippable); the tour teaches the screens after sign-in and shows
  once per account. They are separate on purpose: the slides sell the idea to someone who has no account yet,
  the tour teaches how to use the app. If it feels too long, the slides can be cut to one screen later.
