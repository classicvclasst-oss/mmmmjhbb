# NIG SELF

**NIG SELF** is a personal Telegram Assistant (Telegram Self-Bot) Android application written in Kotlin and Jetpack Compose, powered by **TDLib** (`io.github.tdlib-android:core`). It connects directly to your own Telegram account, handles incoming messages as a smart personal secretary in the background, and preserves all classic self-bot automation modules and utilities.

## Features

- **Direct Telegram Authentication (TDLib):**
  - Sign in directly using your Telegram phone number with country code.
  - Official Telegram verification code flow with resend support.
  - Conditional 2FA cloud password prompt (shown only when Telegram requires it).
  - Encrypted local session persistence secured with `AndroidKeyStore` AES-GCM keys.
- **Smart Personal Secretary:**
  - Works continuously in foreground or background via Android `dataSync` Foreground Service.
  - Configurable availability modes: **Paused**, **When Away**, and **Always Active**.
  - Human-like typing indicators, customizable auto-reply message, anti-duplicate per-chat cooldowns, private-chat filter, keyword `/Freplay` matching, and live Telegram self-commands.
- **Profile Studio & Self-Bot Modules:**
  - Live `TimeName`, `Dynamic Bio` (with Jalali calendar & rotating heart emojis), `Random First Name`, and `TimePic` canvas overlay using `Freshman.ttf` synced directly to Telegram.
  - Silent user moderation (`/silent` auto-delete + 10-strike block, `/GSilent`), active timers (`newtimer`), command console, 4-page bilingual helper manual, and network/QR/image utilities.

## Setup (Telegram API Credentials)

To connect to Telegram via TDLib, obtain an `api_id` and `api_hash` from [my.telegram.org](https://my.telegram.org) and configure:

- `TELEGRAM_API_ID`
- `TELEGRAM_API_HASH`

Set both in the **Secrets** panel in AI Studio (or a local `.env` file based on `.env.example` when building locally in Android Studio) before compiling.
