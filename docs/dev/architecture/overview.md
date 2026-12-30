# Wanda Architecture Overview

Single Gradle module `:app`, package root `com.wander.android`.

## 1. Package Structure

```
core/       audio (Media3), cache, database (Room), network (Ktor/OkHttp), security, permissions
data/       model · sources/<name> (one per backend) · repository
di/         Hilt modules, one per concern
ui/         theme · navigation · components · screens/<screen>
```

## 2. Core Architectural Invariants

- **`IMusicSource` single abstraction**: Adding a music source means adding a package under `data/sources/` and an `@IntoSet` Hilt binding.
- **Capabilities-driven UI**: Every source declares a `SourceCapabilities`. The UI checks capabilities to show, hide, or disable actions. Sources never fake capabilities.
- **Offline truth in Room**: Remote network responses are persisted into SQLite/Room first, then observed by UI layers as Flows.
- **Media3 owns playback**: `PlaybackService` exclusively instantiates and controls the `ExoPlayer` instance. The UI communicates through a `MediaController`.
- **Repository barrier**: ViewModels communicate only with repositories, never directly with DAOs or backend sources.

## 3. Battery & Hardware Constraints

- No polling loops. Playback position updates are driven by `Player.Listener` combined with a tick timer active only while playing and when the UI lifecycle is `STARTED` (`repeatOnLifecycle`).
- Hardware audio offload is enabled, except at a non-1× speed, under silence skipping, for a livestream, or while a Bluetooth output is connected (see `offloadAllowed`). `WAKE_MODE_NETWORK` is acquired only during active network streaming (`WAKE_MODE_NONE` for local file playback).
- Background jobs run via WorkManager constrained by `UNMETERED + charging + !battery-low`.
  The exceptions move a few kilobytes and are useless late, so they take any connection while the battery is not low:
  `ArtistReleaseWorker` (6 h) and `SocialCatchUpWorker` (30 min, only while paired).

## 4. Security & Privacy

- Secrets (tokens, passwords, API keys) live exclusively in `EncryptedSharedPreferences` (`SecureStorage`). Never store secrets in Room, logs, or unencrypted preferences.
- Never log URLs, auth tokens, session cookies, passwords, stream URLs, or a request's query string.
- App flags: `allowBackup = false`. Network policy is hybrid, not a blanket `usesCleartextTraffic = false`:
  `network_security_config.xml` permits cleartext at the manifest level (`base-config`) because P2P
  peers and self-hosted LAN servers sit at dynamic IPs no static domain list can enumerate; the real
  enforcement is application-layer, in `HttpClientFactory`'s shared `OkHttpClient` interceptor, which
  rejects plain HTTP to any host that isn't private/loopback/`.local`. Public/WAN traffic is HTTPS-only.
- Navidrome can have a second, home address (`data/sources/navidrome/home/`). The main address stays the server's
  identity in Room, cache keys, artwork URLs, shares and Agro; `HomeAddressRouting`, an OkHttp interceptor placed after
  the request signer, swaps it on `/rest/` requests as they leave. Every client that reaches the server must install it.
  Credentials only go to the home address once `HomeAddressChooser` has recognised it: the phone is on the network it
  was saved on (`NetworkIdentity`: subnet, gateway, DNS, domain and the router's link-local IPv6 address, none of which
  needs a permission), a `ping` without credentials was answered by a Subsonic server, and the network is asked for
  again once the connection is open. Never on mobile data or behind a VPN. A failed read is asked again at the main
  address; a write that may have gone out is not.
- Zero third-party telemetry, crash reporting, or analytics SDKs.
- `core/crash` writes an uncaught exception to `noBackupFilesDir` and passes it on to the system. Only
  names fixed at compile time are kept: `StackLine` and `SafeMessage` are the allow-lists, and nothing
  else of an exception, a thread or an ANR trace may be copied. The bug report page
  (`BugReportRepository`) is the only reader, and has no network code.
- To read a report from a release, take `mapping-vX.Y.Z.txt.gz` from that release, check that the
  `pg_map_id` at its head is the report's `map`, and run `retrace mapping.txt report.txt`.
- Incognito mode completely suppresses scrobbles and play-count increments.
- Outbound third-party metadata lookups (LRCLIB) are gated behind an explicit, on-by-default consent
  toggle in Settings → Privacy (`SecureStorage.isExternalLyricsEnabled`), independent of Agro pairing.
