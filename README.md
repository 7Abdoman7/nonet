# NoNet

Cut the internet of individual Android apps (Wi-Fi **and** mobile data) with one toggle. No root needed.

- Lists every app on your phone with a toggle next to it
- Search bar to find apps fast
- **Blocked** tab to review and unblock apps
- Remembers your choices, re-applies after reboot
- No internet permission, no ads, no tracking, no accounts

## Screenshots

<p>
  <img src="docs/screenshot-all-apps.png" width="260" alt="All apps tab with 8 Ball Pool blocked">
  <img src="docs/screenshot-blocked.png" width="260" alt="Blocked tab">
</p>

## How it works

Android has no root-free API to block a single app. NoNet starts a local VPN that **only** the apps you pick are routed into, and drops every packet they send. All other apps bypass it. Nothing ever leaves your phone.

## Install

### Option A: Obtainium (automatic updates, recommended)

1. Install [Obtainium](https://github.com/ImranR98/Obtainium/releases) (free, open source).
2. In Obtainium tap **Add App** and paste:
   ```
   https://github.com/7Abdoman7/nonet
   ```
3. Tap **Add**, then **Install**. Obtainium tells you whenever a new release is out and updates NoNet for you.

### Option B: Manual download

1. Download `NoNet.apk` from the [Releases](../../releases) page.
2. Open it. Android asks to allow installs from your browser/file manager: allow it.
3. If Play Protect warns about an unknown app, tap **More details → Install anyway**. This is normal for apps not from the Play Store.
4. Optional: check the download matches the SHA-256 listed in the release notes (`sha256sum NoNet.apk`).

> **Note:** NoNet's code was written with AI assistance (Claude). The source is fully open (MIT) for anyone to review.

### Permissions

| Permission | Why |
|---|---|
| VPN (system dialog on first toggle) | Required to block traffic per app |
| See installed apps | To list apps |
| Run after boot | To re-apply blocking after a restart |
| Notifications (Android 13+) | Optional |

## Limitations

- Blocked apps still see "connected" and just time out. Only root can fake "no network".
- A VPN key icon shows in the status bar while blocking.
- Android allows one VPN at a time, so NoNet can't run alongside another VPN app.
- Only apps with a launcher icon are listed.
- Some phones (Tecno/Infinix HiOS, Xiaomi, etc.) kill background apps: set NoNet's battery to "No restrictions".

## Build

```bash
./gradlew assembleDebug
```

For a release build, create your own keystore and a `keystore.properties` (see `app/build.gradle.kts`).

## Privacy

See [PRIVACY.md](PRIVACY.md). License: [MIT](LICENSE).
