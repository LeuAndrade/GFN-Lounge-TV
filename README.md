# GFN Lounge TV

An independent GeForce NOW client for **Android TV**. Browse games with your TV remote, pick the store where you own a title, and start streaming inside the app. Use your gamepad to play, switch to mouse mode for a launcher, or bring up the TV keyboard without leaving the stream.

**[Download the Android TV APK · v0.4.0](https://github.com/LeuAndrade/GFN-Lounge-TV/releases/download/v0.4.0/GFN_Lounge_TV_0.4.0.apk)** · [All releases](https://github.com/LeuAndrade/GFN-Lounge-TV/releases) · [Streaming settings](#streaming-settings) · [In-game controls](#in-game-controls)

![Home screen with the Brick By Brick feature, Jump back in, and GFN Thursday](docs/screenshots/home.png)

## 0.5.0 preview in the source tree

The APK linked above is the **0.4.0 release**. The changes below are available in the current source. Run `PREVIEW=1 bash build.sh` on Linux with JDK 17 or 21, curl, zip and unzip to build a separate **GFN Lounge TV Preview** installation. It has its own settings and requires a new sign-in. Do not uninstall your existing app to test it.

- **Physical mouse** — Settings → Capture mouse requests Android pointer capture during gameplay. Move the mouse continuously without hitting the screen edge. Back releases it for the menu. Disable capture if your device handles relative input poorly.
- **Key mapping** — Settings → Key mapping → Add binding lets you press a button and choose the keyboard key to send in game. If your physical keyboard sends Android Back instead of Escape, select **Physical keyboard Back → Escape**. The TV remote still opens the in-game menu, where **Esc** sends a single key press. Select an existing binding to change or remove it.
- **Local multiplayer** — Up to four compatible gamepads get independent player slots in order of first input. The game must support local multiplayer. Disconnecting a pad releases its buttons and frees its slot.
- **MediaTek TVs** — Low latency and Direct MediaCodec now check the decoder’s reported limits and retry with fewer options if video fails to start.
- **Stream diagnostics** — Stats separates the requested mode from the mode confirmed by the provider. A dash means the server has not reported a value. The panel heading shows the measured video resolution when available.
- **Experimental 4K profile** — Settings → 4K profile → Samsung Tizen identifies the client as a Samsung TV on supported 4K requests. It is off by default. Your provider may reject this profile or restrict your account. A compatible plan and device are still required. 4K and 120 FPS depend on the server.
- **Sign-in and launch** — The app no longer asks for your age or sends a user-entered age at launch. Any account verification required by your provider still applies.

Thanks to [@jbalucha](https://github.com/jbalucha) for the [MediaTek fix](https://github.com/LeuAndrade/GFN-Lounge-TV/pull/1), [controller support](https://github.com/LeuAndrade/GFN-Lounge-TV/pull/2), [stream diagnostics](https://github.com/LeuAndrade/GFN-Lounge-TV/pull/3) and [4K profile](https://github.com/LeuAndrade/GFN-Lounge-TV/pull/4). The preview limits logging to stream modes and makes the alternative TV profile optional.

## Get started

You’ll need an Android TV or TV box running **Android 8.0 or later**, an up-to-date Android System WebView, and a controller compatible with your game. The interface supports **English** and **Brazilian Portuguese**.

1. Install the APK on your TV and open **GFN Lounge TV** from the launcher.
2. Select your GeForce NOW provider. Scan the QR code with your phone and confirm the device. If you want to look around first, choose **Explore as a guest**.
3. Open **Stores** to link your accounts. Then choose a game, select the store you use for that game, and press **Play now**.

On a shared TV, open your profile and choose **Sign out → Sign out on TV** to clear the saved login and local play history.

## Find your next game

**Home** rotates through featured titles. Use the arrows to browse at your own pace, or choose **See all** on a row to open the full collection. The catalog refreshes automatically. Featured games and categories vary by account, region, and provider.

**Jump back in** shows up to 20 recently played games, newest first. It combines play history from your account with games streamed on this TV. When **GFN Thursday** is available, your recent games appear directly above it.

| Catalog | My library |
| --- | --- |
| [![Catalog with title search, genre filter, and alphabetical sorting](docs/screenshots/catalog.png)](docs/screenshots/catalog.png) | [![My library with Resident Evil 4 selected using the controller](docs/screenshots/library.png)](docs/screenshots/library.png) |
| Search by title, filter by genre, and switch between **A–Z** and **Z–A**. Browse up to 20 games per page or select **Reset** to clear filters. | Open a saved game directly from **Library**. Use **Refresh** to check for changes after updating your collection. |

## Connect stores and choose a game

| Connected stores | Game details |
| --- | --- |
| [![Connected stores showing linked accounts and stores available to connect](docs/screenshots/connected-stores.png)](docs/screenshots/connected-stores.png) | [![Resident Evil 4 details with Steam selected, automatic server selection, and Play now](docs/screenshots/game-details.png)](docs/screenshots/game-details.png) |

In **Stores**, choose **Connect** and scan the QR code on your phone. Once the service confirms the connection, the store shows **Linked**. Depending on your provider, you may see Steam, Xbox, Epic Games Store, Gaijin.net, GOG, Battle.net, or Ubisoft Connect. Some games still ask you to sign in when they launch.

Open a game to see its publisher, genres, description, and supported stores. If you own the Steam edition, for example, select **Steam** before pressing **Play now**. **Add to library** saves the title to your GeForce NOW collection. You still need access to the game through the selected store.

**Can I resume a game from Jump back in?** The row shows what you played recently. Open the game to check whether the provider still has a session for that game and store. If it does, **Resume session** replaces **Play now** and reconnects you to the existing session.

## Follow the queue

![Resident Evil 4 queue showing position 80, 16 seconds elapsed, and about two minutes remaining](docs/screenshots/queue.png)

The queue screen shows your selected region, resolution, and frame rate alongside three separate readings.

- **Queue position** is the latest position reported by the provider. Check **Updated just now** to see whether the service is still responding, even if the number stays the same.
- **Time in queue** counts how long you’ve already waited.
- **Estimated wait** shows how much longer you may have to wait. The app uses the provider’s estimate when available. Otherwise, it estimates the time from recent changes in your position. The estimate can change or disappear if the queue stops moving.

Keep the app open while you wait. If your plan requires an ad, the app tries to play it on the queue screen. **Cancel** asks for confirmation before you give up your place.

## Streaming settings

Start with **Native / Hardware** and the **Compatible** decoder. Open **Network test → Run test** to check TCP latency, jitter, and download speed before choosing a region or bitrate. In-game ping can differ from the preflight test.

| Setting | Available choices |
| --- | --- |
| Server | **Automatic** or a region offered by your provider. The app remembers your choice for each provider. |
| Resolution | 720p, 1080p, 1440p, or 2160p (4K) |
| Frame rate | 30, 60, or 120 FPS |
| Bitrate | Selectable limits from 5 to 100 Mbps |
| Codec | Automatic, H.264, HEVC (H.265), or AV1 |

These settings describe the stream you request. Your TV, display, connection, membership, and provider determine what the session can deliver.

### Playback engines and decoders

**Native / Hardware** uses WebRTC on Android and offers three decoder modes. **WebView** runs a WebRTC player inside the app using the formats supported by Android System WebView. Try it if Native has trouble displaying video on your TV.

| Native decoder | How it handles video |
| --- | --- |
| **Compatible** | Uses the standard WebRTC decoder and prefers hardware decoding when available. This is the default. |
| **Low latency** | Uses FastDecoder to control MediaCodec and send frames to a texture for rendering. Low-latency support varies by device. |
| **Direct MediaCodec** | Uses SurfaceDecoder to send frames straight to a SurfaceView, skipping the intermediate texture rendering step. |

## In-game controls

Press **Back** during a stream to open the menu in the upper-left corner.

| Menu item | What you can do |
| --- | --- |
| **Keyboard** | Use the TV’s on-screen keyboard to enter text in a game or launcher. |
| **Mouse** | Move the pointer with the D-pad or left stick. Press **OK** or **A** to left-click, **B** to right-click, and **Back** to leave mouse mode. |
| **••• → Stats** | Toggle live stream statistics without interrupting play. |
| **••• → End session** | Open the exit menu and choose what happens to the running game. |

### Read the statistics

The overlay updates about once per second while enabled. **Ping** measures the network round trip. **Decode** shows the average time your TV takes to decode one video frame, in milliseconds. At 60 FPS, a new frame arrives roughly every 16.7 ms, which gives you a reference when comparing decoder modes.

The panel also reports received FPS, video bitrate, jitter, buffer delay, audio and video packet loss, dropped frames, and freezes when the playback engine provides them. If the picture stutters, compare **Received FPS** with **Decode** and **Dropped frames** to see whether frames are arriving steadily and how the TV is handling them.

### Leave now or come back later

- **Back** closes the menu and returns to the game.
- **Disconnect and keep session** disconnects this TV. You can resume while the provider keeps the session available. Save your progress before disconnecting.
- **End session** asks the provider to close the game.

---

GFN Lounge TV is an experimental, community-developed client. It is independent of NVIDIA. GeForce NOW and the games shown in the screenshots belong to their respective owners.

[Credits and licenses](assets/NOTICE.txt) · [Report an issue](https://github.com/LeuAndrade/GFN-Lounge-TV/issues/new)
