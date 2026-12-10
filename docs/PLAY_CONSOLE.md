# Play Console answers (CoShare)

Answers for Play Console > Policy > App content, worked out from what the app actually does. Keep this in step
with the app: **update the Data safety form whenever push (OneSignal) or any new data collection ships.**
Last updated: 2026-12-10.

## URLs and contact
- Privacy policy: https://apps.alxayeed.com/coshare/privacy-policy/
- Account deletion: https://apps.alxayeed.com/coshare/delete-account/
- Contact email: coshare@alxayeed.com (forwards to the owner's inbox via Cloudflare Email Routing)
- Site source: `site/` in this repo, deployed by Cloudflare Pages project `alxayeed-apps` from `main`.

## Data safety
- Collects or shares user data: **Yes**. Encrypted in transit: **Yes** (HTTPS). Users can request deletion: **Yes**
  (in the app, and at the deletion URL above).
- Nothing is **shared** with third parties. Supabase (hosting) and Google (sign-in, Firebase Cloud Messaging)
  process data for us as service providers, which Play does not count as sharing.

| Category > type | Collected | Required | Purpose |
| --- | --- | --- | --- |
| Personal info > Name | Yes | Yes | App functionality, Account management |
| Personal info > Email address | Yes | Yes | App functionality, Account management |
| Personal info > Other info (account password, kept only as a one-way hash) | Yes | Optional | App functionality, Account management |
| Personal info > User IDs | Yes | Yes | App functionality, Account management |
| Financial info > Other financial info (the money entries users type in) | Yes | Optional | App functionality |
| Messages > Other in-app messages (project chat) | Yes | Optional | App functionality |
| Photos and videos > Photos (receipts, chat photos, cover image) | Yes | Optional | App functionality |
| Device or other IDs (OneSignal / Firebase notification ID) | Yes | Required | App functionality (notifications) |

OneSignal (push) is live from build 4. Its notifications can carry the sender name and the start of a chat message, which
the privacy policy states. Merged release manifest checked: no location or AD_ID permission.

Not collected: location, contacts, audio, files, app activity or analytics, web history, crash logs (Play collects
those itself), health, advertising ID. Biometric lock uses the phone's own prompt and no biometric data leaves
the phone.

## Other App content forms
- **Ads:** No, the app has no ads.
- **Advertising ID:** No (checked: the merged release manifest has no AD_ID permission).
- **App access:** all or some functionality is restricted. Give the reviewer an **email + password test account** (tap
  "Use email instead" on the sign-in screen), created and pre-confirmed by the owner, with a short project already in it.
  No Google access is shared. Never use a personal account; delete or change its password after review.
- **Target audience:** 18 and over. Not designed for children; not in Families.
- **Content rating (IARC):** category Utility / Productivity. No violence, sex, profanity, drugs or gambling.
  Answer **Yes** to "users can interact or exchange content" (partner chat and photos). No location sharing, no
  digital purchases. Expect Everyone / 3+ with a "users interact" note.
- **Financial features:** the app only records money; it does not move money, lend, or hold funds. Pick the
  closest "record keeping / personal finance" option if one is offered, otherwise none.
- **Government, health, news, COVID-19, social-media-account-linking:** No.

## Store listing
- Contact email: coshare@alxayeed.com. Website: https://apps.alxayeed.com/coshare/
- Assets live in `Store Listing/` (outside the repos): icon 512, feature graphic 1024x500, screenshots.
