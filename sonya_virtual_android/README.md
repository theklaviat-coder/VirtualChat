# VirtualChat 0.3.0

Android chat app + optional Cloudflare Worker proxy for the OpenAI Responses API.

## Android features
- Telegram-inspired chat UI.
- Local message history saved on device.
- Editable display name and avatar.
- Light/dark mode and wallpaper presets.
- AI endpoint and app access token settings.
- Sends recent chat history (up to 24 messages) to the configured HTTPS worker.
- Does not store the provider API key in the APK.

## Backend deployment
The `worker/` folder contains a Cloudflare Worker. A parent/guardian should manage any developer account and billing setup if required.

1. Create a Worker named `virtualchat-ai` and deploy `worker/src/index.js`.
2. Configure secrets:
   - `OPENAI_API_KEY`: provider API key (keep private; never put it in the Android app or GitHub source).
   - `APP_ACCESS_TOKEN`: a separate long random access token for this app.
3. Optional variable `OPENAI_MODEL`, default `gpt-6.1-terra`.
4. Copy the Worker HTTPS URL.
5. In app Settings, enter the Worker URL and the `APP_ACCESS_TOKEN`.

The Worker calls `https://api.openai.com/v1/responses`, uses the Responses API, and extracts `output_text`.

## Important limitations
- The AI is clearly labelled as a virtual character, not the real person.
- The RAR exports have not yet been imported or analyzed. Do not assume the character already knows their contents.
- The current `sometimes initiate` switch is saved, but actual scheduled messages and notifications are not implemented yet.
- No image/video generation is implemented yet.
- Do not use another person's photos or create synthetic media that could be mistaken for genuine photos of them.

## Build APK with GitHub Actions
The workflow builds a debug APK on every push to `main` or when manually started from Actions. Download artifact `VirtualChat-debug-apk`.
