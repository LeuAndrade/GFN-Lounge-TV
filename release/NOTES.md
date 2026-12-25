## GFN Lounge TV 0.5.0 Preview

Download **GFN_Lounge_TV_Preview_0.5.0.apk** under **Assets**. Requires Android 8.0 or later.

> [!IMPORTANT]
> This preview uses a different signing key and package name. It installs alongside [v0.4.0](https://github.com/LeuAndrade/GFN-Lounge-TV/releases/tag/v0.4.0). Keep your existing installation and open **GFN Lounge TV Preview** to sign in again. Settings are separate.

### Sign-in notice and optional retry

Install this APK over the previous 0.5.0 Preview. The QR sign-in screen now displays an 18+ declaration in English and Brazilian Portuguese. Signing in does not override account restrictions or guarantee access to every title.

If you see HTTP 500 / Status 4 / 8A8C0000 with no active session and no age from the account, choose **Retry with my age**. You can enter your actual age for the app to send to the provider for that launch only. The app does not save the value. You can also retry without entering it or choose another server. The error may have other causes.

[Source for this updated APK](https://github.com/LeuAndrade/GFN-Lounge-TV/tree/df91af9549015e33f4a89239b7f28c0c7fa9990d3b0a7bb6de4cfcad37d81622)

### What’s new

- **Physical mouse** — Settings → Capture mouse requests Android pointer capture during gameplay. Move the mouse continuously without hitting the screen edge. Back releases it for the menu. Disable capture if your device handles relative input poorly.
- **Key mapping** — Settings → Key mapping → Add binding lets you press a button and choose the keyboard key to send in game. If your physical keyboard sends Android Back instead of Escape, select **Physical keyboard Back → Escape**. The TV remote’s Back button opens the in-game menu, where **Esc** sends a single key press. Select an existing binding to change or remove it.
- **Local multiplayer** — Up to four compatible gamepads get independent player slots in order of first input. The game must support local multiplayer. Disconnecting a pad releases its buttons and frees its slot.
- **MediaTek TVs** — Low latency and Direct MediaCodec now check the decoder’s reported limits and retry with fewer options if video fails to start.
- **Stream diagnostics** — Stats separates the requested mode from the mode confirmed by the provider. A dash means the server has not reported a value. The panel heading shows the measured video resolution when available.
- **Experimental 4K profile** — Settings → 4K profile → Samsung Tizen identifies the client as a Samsung TV on supported 4K requests. It is off by default. Your provider may reject this profile or restrict your account. A compatible plan and device are still required. 4K and 120 FPS depend on the server.
- **Sign-in and launch** — Account information takes priority. Provider age checks and game licenses still apply.

Thanks to [@jbalucha](https://github.com/jbalucha) for the [MediaTek fix](https://github.com/LeuAndrade/GFN-Lounge-TV/pull/1), [controller support](https://github.com/LeuAndrade/GFN-Lounge-TV/pull/2), [stream diagnostics](https://github.com/LeuAndrade/GFN-Lounge-TV/pull/3) and [4K profile](https://github.com/LeuAndrade/GFN-Lounge-TV/pull/4). The preview limits logging to stream modes and makes the alternative TV profile optional.

### Testing and feedback

Automated tests covered controller slots, session requests, queue updates, and the in-game menu. Live streaming on physical TVs still needs validation. Please [report issues](https://github.com/LeuAndrade/GFN-Lounge-TV/issues/new) with your TV model, Android version, playback engine, and decoder. Leave out account details and sign-in codes.

### APK SHA-256

```text
0e51729c2eb619cc00a0cccf7afb7571bc10c42a233b80fb5edc8504ea9e9c2d
```