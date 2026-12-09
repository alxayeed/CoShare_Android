# CoShare: release to Play Internal testing

The tester build is the **`uat`** flavor (hosted Supabase). Its app name is just **CoShare**, and the
version is `0.1.0` until we decide the app is stable. `dev` stays for the local Supabase stack only.

Run Gradle commands from the repository root.

---

## Part 1: build a signed bundle

### 1. Create the upload key (once)

Keep the keystore **outside the repo** (`*.jks` and `*.keystore` are already git-ignored, but outside
is safer).

```bash
mkdir -p ~/coshare-keys
keytool -genkeypair -v \
  -keystore ~/coshare-keys/coshare-upload.jks \
  -alias coshare-upload \
  -keyalg RSA -keysize 2048 -validity 10000
```

- It asks for a keystore password, a key password (you can reuse the same), and your name details.
- **Back up the `.jks` file and both passwords** in two places (for example a password manager and an
  offline copy). Losing the upload key means a support request to Google to reset it.

### 2. Tell Gradle about it

Add these four lines to `local.properties` (git-ignored; the template is in `local.properties.example`):

```properties
COSHARE_UPLOAD_STORE_FILE=/home/<you>/coshare-keys/coshare-upload.jks
COSHARE_UPLOAD_STORE_PASSWORD=<keystore password>
COSHARE_UPLOAD_KEY_ALIAS=coshare-upload
COSHARE_UPLOAD_KEY_PASSWORD=<key password>
```

Also confirm `COSHARE_REMOTE_SUPABASE_ANON_KEY` is set in the same file. A release build with a blank
key cannot talk to the backend.

### 3. Build the bundle

```bash
./gradlew bundleUatRelease
```

Output: `app/build/outputs/bundle/uatRelease/app-uat-release.aab`

Check it is signed with your upload key and see its fingerprint:

```bash
jarsigner -verify -verbose -certs app/build/outputs/bundle/uatRelease/app-uat-release.aab | tail -5
keytool -list -v -keystore ~/coshare-keys/coshare-upload.jks -alias coshare-upload | grep -E "SHA1|SHA256"
```

### 4. Upload to Internal testing

1. Play Console, open the CoShare app, **Testing, Internal testing**.
2. **Testers** tab: create an email list and add the Google accounts of your testers. Copy the
   **opt-in link** at the bottom of that tab.
3. **Releases** tab: **Create new release**. Choose **Play App Signing** when asked (the default).
4. Upload the `.aab`, give the release a name (for example `0.1.0 (1)`), then **Next, Save, Go to
   overview, Send for review / Start rollout to Internal testing**.
5. Each tester opens the opt-in link, accepts the invite, then installs from the Play Store link.
   Internal testing does not need Google review and is usually live within minutes.

Every new upload needs a **higher `versionCode`** (`versionCode` in `app/build.gradle.kts`, currently
`1`). Bump it by one for each upload; `versionName` stays `0.1.0` until we change it.

---

## Part 2: make Google sign-in work for Play-installed builds

A build installed from Play is re-signed with Google's **app signing key**, not your upload key.
Google sign-in checks that key, so it must be registered. Do this after the **first upload** (Play
Console only shows the key then).

### 1. Find the app signing fingerprint

Play Console, CoShare, **Test and release, App integrity, Play app signing**. Copy the
**SHA-1** of the **App signing key certificate**. (Also note your **Upload key certificate** SHA-1.)

### 2. Register it with Google Cloud

1. [Google Cloud Console](https://console.cloud.google.com), pick the project that owns CoShare's
   OAuth clients, then **APIs & Services, Credentials** (or **Google Auth Platform, Clients**).
2. You already have an **Android** client for package `com.raindropstudio.coshare` (it holds your
   debug key SHA-1). An Android client is tied to one package plus one SHA-1, so **create new Android
   clients** rather than editing it:
   - Package name: `com.raindropstudio.coshare`
   - SHA-1: the **Play app signing key** SHA-1 from step 1 (required)
   - Optionally one more with the **upload key** SHA-1 (only needed if you sideload a release build
     signed with your own key)
3. Do **not** change the **Web** client. The app's `GOOGLE_WEB_CLIENT_ID` is the web client; no app
   change is needed.
4. New clients can take several minutes to start working.

### 3. Let your testers sign in (consent screen)

Cloud Console, **Google Auth Platform, Audience**:

- If **Publishing status** is **Testing**, only the emails under **Test users** can sign in. Either add
  every tester's Gmail address there (limit 100), or click **Publish app** to move to production.
- CoShare only asks for basic sign-in (openid, email, profile), which does not need Google's
  verification review, so publishing is safe and easier for outside testers.

### 4. Optional: Firebase

Firebase, Project settings, your Android app: add the same SHA-1 / SHA-256 fingerprints. Only needed
for Firebase features that check them; sign-in itself uses the Cloud Console clients above.

### 5. Test

Install from the Internal testing link on a phone that is **not** one you sideloaded onto, sign in
with a tester account, and check the first screen loads your projects. If sign-in fails with a generic
error, the usual causes are: wrong or missing SHA-1 in step 2, the consent screen still in Testing
without that email, or not enough time passed since creating the client.

---

## Before each upload: quick checklist

- [ ] `versionCode` is higher than the last upload
- [ ] `./gradlew testUatDebugUnitTest lintUatDebug` passes
- [ ] `./gradlew bundleUatRelease` succeeds and is signed with the upload key
- [ ] Supabase migrations pushed and the edge function deployed (`docs/DEPLOYMENT.md`)
- [ ] Release notes for testers written
