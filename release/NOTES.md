## GFN Lounge TV 0.5.0 Preview

Download **GFN_Lounge_TV_Preview_0.5.0.apk** under **Assets**. Requires Android 8.0 or later.

> [!IMPORTANT]
> This preview uses a different signing key and package name. It installs alongside [v0.4.0](https://github.com/LeuAndrade/GFN-Lounge-TV/releases/tag/v0.4.0). Keep your existing installation and open **GFN Lounge TV Preview** to sign in again. Settings are separate.

### Launch hotfix · same version

Install this APK over the previous 0.5.0 Preview. **Sign out on the TV and sign in again using the QR code** to refresh the permissions requested by the previous build. This update restores account information used when requesting a new session. If the provider returns HTTP 500 / Status 4 / 8A8C0000, the app can now suggest refreshing your login when the account age is missing. The error can also have other causes.

[Source for this updated APK](https://github.com/LeuAndrade/GFN-Lounge-TV/tree/bd8f9138dcb3645b46aba93b02cbdfd9a6faad9aa8ded21048ffaa1225469af7)

### What’s new

- **Physical mouse** — Settings → Capture mouse requests Android pointer capture during gameplay. Move the mouse continuously without hitting the screen edge. Back releases it for the menu. Disable capture if your device handles relative input poorly.
- **Key mapping** — Settings → Key mapping → Add binding lets you press a button and choose the keyboard key to send in game. If your physical keyboard sends Android Back instead of Escape, select **Physical keyboard Back → Escape**. The TV remote’s Back button opens the in-game menu, where **Esc** sends a single key press. Select an existing binding to change or remove it.
- **Local multiplayer** — Up to four compatible gamepads get independent player slots in order of first input. The game must support local multiplayer. Disconnecting a pad releases its buttons and frees its slot.
- **MediaTek TVs** — Low latency and Direct MediaCodec now check the decoder’s reported limits and retry with fewer options if video fails to start.
- **Stream diagnostics** — Stats separates the requested mode from the mode confirmed by the provider. A dash means the server has not reported a value. The panel heading shows the measured video resolution when available.
- **Experimental 4K profile** — Settings → 4K profile → Samsung Tizen identifies the client as a Samsung TV on supported 4K requests. It is off by default. Your provider may reject this profile or restrict your account. A compatible plan and device are still required. 4K and 120 FPS depend on the server.
- **Sign-in and launch** — The app uses the numeric age supplied by your provider when available. There is no local age prompt. Account restrictions still apply.

Thanks to [@jbalucha](https://github.com/jbalucha) for the [MediaTek fix](https://github.com/LeuAndrade/GFN-Lounge-TV/pull/1), [controller support](https://github.com/LeuAndrade/GFN-Lounge-TV/pull/2), [stream diagnostics](https://github.com/LeuAndrade/GFN-Lounge-TV/pull/3) and [4K profile](https://github.com/LeuAndrade/GFN-Lounge-TV/pull/4). The preview limits logging to stream modes and makes the alternative TV profile optional.

### Testing and feedback

Automated tests covered controller slots, session requests, queue updates, and the in-game menu. Live streaming on physical TVs still needs validation. Please [report issues](https://github.com/LeuAndrade/GFN-Lounge-TV/issues/new) with your TV model, Android version, playback engine, and decoder. Leave out account details and sign-in codes.

### APK SHA-256

```text
5deff741c9f839c85c634b2f5187ebba629f27f571b6bcb5710a17d16f50b51e
```