## GFN Lounge TV 0.5.0 Preview

Download **GFN_Lounge_TV_Preview_0.5.0.apk** under **Assets**. Requires Android 8.0 or later.

> [!IMPORTANT]
> This preview uses a different signing key and package name. It installs alongside [v0.4.0](https://github.com/LeuAndrade/GFN-Lounge-TV/releases/tag/v0.4.0). Keep your existing installation and open **GFN Lounge TV Preview** to sign in again. Settings are separate.

### What’s new

- **Physical mouse** — Settings → Capture mouse requests Android pointer capture during gameplay. Move the mouse continuously without hitting the screen edge. Back releases it for the menu. Disable capture if your device handles relative input poorly.
- **Key mapping** — Settings → Key mapping → Add binding lets you press a button and choose the keyboard key to send in game. If your physical keyboard sends Android Back instead of Escape, select **Physical keyboard Back → Escape**. The TV remote’s Back button opens the in-game menu, where **Esc** sends a single key press. Select an existing binding to change or remove it.
- **Local multiplayer** — Up to four compatible gamepads get independent player slots in order of first input. The game must support local multiplayer. Disconnecting a pad releases its buttons and frees its slot.
- **MediaTek TVs** — Low latency and Direct MediaCodec now check the decoder’s reported limits and retry with fewer options if video fails to start.
- **Stream diagnostics** — Stats separates the requested mode from the mode confirmed by the provider. A dash means the server has not reported a value. The panel heading shows the measured video resolution when available.
- **Experimental 4K profile** — Settings → 4K profile → Samsung Tizen identifies the client as a Samsung TV on supported 4K requests. It is off by default. Your provider may reject this profile or restrict your account. A compatible plan and device are still required. 4K and 120 FPS depend on the server.
- **Sign-in and launch** — The app no longer asks for your age or sends a user-entered age at launch. Any account verification required by your provider still applies.

Thanks to [@jbalucha](https://github.com/jbalucha) for the [MediaTek fix](https://github.com/LeuAndrade/GFN-Lounge-TV/pull/1), [controller support](https://github.com/LeuAndrade/GFN-Lounge-TV/pull/2), [stream diagnostics](https://github.com/LeuAndrade/GFN-Lounge-TV/pull/3) and [4K profile](https://github.com/LeuAndrade/GFN-Lounge-TV/pull/4). The preview limits logging to stream modes and makes the alternative TV profile optional.

### Testing and feedback

Automated tests covered controller slots, session requests, queue updates, and the in-game menu. Live streaming on physical TVs still needs validation. Please [report issues](https://github.com/LeuAndrade/GFN-Lounge-TV/issues/new) with your TV model, Android version, playback engine, and decoder. Leave out account details and sign-in codes.

### APK SHA-256

```text
65b9f6ec0baad8eee2a2c1b09ac15899c3ad023a724b8c158174c998912984db
```