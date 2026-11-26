# PantryPulse

PantryPulse is a native Android app that turns fridge ingredients into a practical dinner plan. Scan a fridge or grocery receipt, review estimated freshness, track ingredients, and cook with what you already have.

Built with Kotlin, Jetpack Compose, CameraX, Supabase Auth and Edge Functions, and OpenRouter's free model router. The app includes ten interface languages, five animated visual themes, and light/dark appearance settings.

## Run

Open this folder in Android Studio, sync Gradle, and run the app on an API 24+ phone or emulator.
Choose **Explore the demo** to try the complete inventory → dinner → cooked loop without an account.
Sample items are labeled and excluded from savings and notifications.

The Supabase project URL and publishable key provided for this project are preconfigured.
They are public app identifiers, not server secrets. The app connects automatically; no backend setup or key entry is shown to users. Developer configuration lives in BackendConfig.kt.

The login gear and Settings tab offer Light, Dark, and System themes. The selection is saved on the device and applies to all screens and system bars.

## Backend deployment

Migrations `202611260001_pantry.sql`, `202611260002_backend_grants.sql`, and the `pantry-ai` and `auth-confirmed` Edge Functions are deployed to project `mzdaluqmsjqeybzkuodq`.

All 13 hosted deployment checks passed, including a real AI meal response, profile creation, RLS isolation, usage telemetry, token refresh and logout. Disposable test data was removed.

**Authentication emails:** the app uses Supabase's standard email links. Tap the signup confirmation link on any device, then return to PantryPulse and sign in. New links redirect to the hosted `auth-confirmed` return page, replacing localhost. The app offers a resend action for expired links. For password recovery, long-press the email's Reset password link, copy it without opening it, and paste it into the app with a new password. The app verifies the recovery proof against the fixed project and checks the account email before changing the password. No custom email template is required for these flows.

Supabase's default email-sender delivery and rate restrictions still apply. Custom SMTP is needed for unrestricted public email delivery or custom email templates. Optional OTP templates remain in `supabase/templates/` but are not pushed by the current configuration. Integration tests generate links using a disposable account and do not send email.
The `OPENROUTER_API_KEY` secret is configured in Supabase. Server secrets are never included in the APK.

The following steps document how to recreate the backend in a new project. Do not rerun the SQL manually on the deployed project.

1. In the Supabase dashboard, open **SQL Editor**, create a query, paste the contents of
   `supabase/migrations/202611260001_pantry.sql`, and run it once. Then run `202611260002_backend_grants.sql` to grant the server access to its meal and usage records.
2. Under **Authentication → Providers → Email**, enable email/password sign-in and email confirmation.
   Configure production SMTP before wider use; default email sending has restrictions.
3. Deploy **auth-confirmed** from `supabase/functions/auth-confirmed/index.ts` with gateway JWT verification disabled. This is a public informational page and processes no credentials. Apply the `auth.site_url` and `auth.additional_redirect_urls` values in `supabase/config.toml` using `npx.cmd supabase config push --remote=mzdaluqmsjqeybzkuodq --yes`.
4. Under **Edge Functions**, create a function named **pantry-ai** and paste
   `supabase/functions/pantry-ai/index.ts`.
5. Disable the gateway JWT verification toggle for this function, as specified in
   `supabase/config.toml`. The handler independently validates the bearer token against
   Supabase Auth and requires a confirmed email before performing any AI operation.
6. In **Edge Functions → Secrets**, add `OPENROUTER_API_KEY` with a newly rotated OpenRouter key.
   Do not put that key in source files, Android resources, Gradle properties, or the APK.
   Supabase supplies `SUPABASE_URL`, `SUPABASE_ANON_KEY`, and `SUPABASE_SERVICE_ROLE_KEY`
   to hosted functions automatically.
7. Deploy the function. Register an account in the app, tap the emailed confirmation link, return to sign in, and scan.
   The app requests runtime camera permission on demand, not during registration.

CLI alternative, after installing the Supabase CLI and signing in:

```text
npx.cmd supabase db push --remote=mzdaluqmsjqeybzkuodq --skip-vault --yes
npx.cmd supabase functions deploy pantry-ai auth-confirmed --remote=mzdaluqmsjqeybzkuodq --use-api --yes
```

Set the OpenRouter secret in the dashboard to avoid putting its value in shell history.

## What works

- Animated login/register/recovery screens with orbital particles, pulsing light, animated titles and expanding forms.
- Five animated visual themes — Pulse, Garden, Citrus, Aurora, and Cosmic — plus saved Light, Dark, and System appearance settings with matching system bar icons.
- Ten languages including Tamil, with saved per-app language preferences, Arabic RTL, localized reminders, and language-aware AI recipes.
- Supabase email/password sign-in, registration with confirmation links, copied-link password recovery, and logout.
- Access and refresh tokens encrypted by AES-GCM with a device-bound Android Keystore key.
- Account-separated persistent local inventory, estimates, editable names/quantities/dates/values.
- CameraX live camera preview with a decorative laser sweep; capture sends one resized JPEG for analysis.
- Fridge and receipt scanning through a signed-in-only Supabase Edge Function.
- Validated JSON food estimates, confidence/cue review, within-scan deduplication and name-based inventory deduplication.
- Urgency groups, animated liquid orbs, gravity-sensor tilt, upward swipe to a consumption confirmation.
- One active dinner card based on the first three unexpired ingredients; four steps, at most 15 minutes.
- Offline vegetable skillet for supported ingredients; no fake AI responses on network failure.
- Cooking removes full listed quantities after confirmation; demo and expired items cannot increase savings.
- Optional local 4:30 PM daily reminder, capped at one per local date and only when real items expire within 48 hours.
- Row-level-security database schema and an atomic per-user quota of 20 AI requests per UTC day, including failures.
- Backend scan counts, model and token usage; image data is not stored by our handler.

## Current scope and limits

This is a single-device, single-member household MVP. Inventory is local, not cloud-synchronized.
The schema includes fridge_items for subsequent household sync work; the current Android app does not write inventory to that table.
The daily reminder is scheduled on Android using WorkManager, not a remote cron/push service.
Android battery management and timezone changes can affect exact timing; 4:30 PM delivery is approximate.
The reminder opens the dinner screen; a network-generated recipe is created when the user requests it.
Meal history and a notification payload are stored on the backend for AI-generated meals.
There is no remote push delivery or lock-screen action that consumes inventory.

Camera overlays are decorative, not world-anchored spatial AR. Detection occurs after a photo capture,
not continuously on every camera frame. There is no automatic deletion based on absent detections;
this avoids removing items hidden behind other food. Low-confidence detections are corrected in review.
The current meal transition animates card content; it is not a fluid shared-element vortex simulation.
Animation frame rate depends on device hardware and has not been profiled to guarantee 60fps.

OpenRouter model ID is fixed to `openrouter/free`, which routes to a compatible free model.
No paid fallback is configured. Free routes are rate-limited, may be unavailable, and may return invalid
JSON; failures are shown for retry. The Gemini model shown in the supplied screenshot lists paid token prices.

Shelf life and visual cues are estimates, never proof of safety. Follow package dates and discard spoiled food.
Savings are user-entered USD values, not measured grocery costs. Cooking/consuming uses the full listed quantity.

## App languages

Settings → Language offers English, Tamil (தமிழ்), Hindi, Arabic, Spanish, French, German,
Portuguese, Simplified Chinese, and Japanese. The same selector is available through the Settings
button on sign-in. AndroidX saves the preference across restarts and integrates with Android 13+
per-app language settings. Arabic uses RTL layout. Interface copy, sample ingredients, offline
recipes, and reminders are localized; user-entered content remains unchanged. New AI requests
include the selected language for recipe text and scan cues; canonical scan ingredient names remain
in English to keep duplicate detection stable. Existing generated recipes are not automatically
rewritten when the language changes.

`LanguageSettingsTest` covers Tamil persistence, all ten core translations, Arabic RTL, and
preservation of the signed-in account and visual theme while changing languages.

## Verification

From Android Studio, run these Gradle tasks:

```text
:app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

Unit tests cover expired-item exclusion, urgency sorting, ingredient selection, safe offline fallbacks, and recovery-link validation (wrong project, wrong type, duplicate fields, user info, insecure URLs, and malformed input).
Run `node supabase/tests/auth-links.mjs` to verify hosted confirmation redirects, account confirmation, copied recovery links and password changes without sending email.
Run `node supabase/tests/smoke.mjs` after Supabase CLI login to test the hosted backend. It creates one temporary confirmed account, checks account isolation and RLS, makes one free-model AI meal request, tests session refresh/sign-out, and removes the test account and its data. CLI credentials are captured in memory and are never logged.

## References

- [OpenRouter free router](https://openrouter.ai/openrouter/free)
- [Supabase email templates](https://supabase.com/docs/guides/auth/auth-email-templates)
- [Supabase Edge Function secrets](https://supabase.com/docs/guides/functions/secrets)
- [Supabase API key migration](https://supabase.com/docs/guides/getting-started/migrating-to-new-api-keys)
