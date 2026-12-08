# Lodestone

Lodestone hosts a real Minecraft-compatible server on an Android phone. It does not simulate a server: it ships a native server executable inside the APK, unpacks the server payload into app storage, launches the engine as a child process, and exposes the real process console, status ping, players and files.

The interface is built around four slabs: **Worlds**, **Live**, **Forge** and **Vault**. No accounts, no subscriptions, no fake plans, no fabricated metrics.

## What is real

- **Native engine.** Cuberite, a C++ Minecraft server, built for Android `arm64-v8a`. The binary is packaged as `jniLibs/arm64-v8a/libcuberite.so`, extracted by Android into the read-only native library directory, and executed from there. Android 10+ blocks execution from writable app storage, so the data directory stays writable while the executable stays in the library directory.
- **Process control.** Start, stop, restart, kill and console input travel through a real `Process` and its stdin/stdout. The Live console is the engine's output, not a script.
- **Server List Ping.** A real handshake and status request is sent to `127.0.0.1:<port>` every three seconds. MOTD, online players, slots, version and latency come from the engine's response.
- **Player tracking.** Join and leave events are parsed from engine output and reconciled with the ping sample.
- **Add-ons.** Plugin folders shipped with the engine are listed from disk and toggled in `settings.ini`. Core is the command/rank plugin; the rest are the bundled plugins.
- **Snapshots.** Real ZIP archives containing `world`, `world_nether`, `world_the_end`, `settings.ini`, `motd.txt`, ranks, bans and whitelist. Restore extracts over the instance after the engine is stopped.
- **LAN address.** The site-local IPv4 address and the instance port are shown and can be copied.
- **Foreground service.** A data-sync foreground service keeps hosting alive while the app is backgrounded, with an ongoing notification.

## Engine limits

- Minecraft **Java 1.8 through 1.14.4** clients. Cuberite does not speak newer protocols; newer clients will be rejected by the engine.
- Cuberite, not Paper/Purpur/vanilla. Plugins are Lua and the plugin catalogue is the one bundled in the payload.
- Internet play requires a router port forward to the phone. Lodestone does not bundle a tunnel or relay.
- `arm64-v8a` devices only. The binary has no x86 build.
- The engine is single-instance per world folder, with one port per running world.

## Requirements

- Android 8.0 (API 26) or newer.
- An arm64 Android device with enough free storage for the world and the ~10 MB engine payload.
- Minecraft Java Edition 1.8–1.14.4 to connect.

## Build

The project builds with JDK 17 and Android SDK 35.

```bash
./gradlew :app:assembleRelease
```

Release signing reads `keystore.properties` from the repository root when present:

```properties
storeFile=keystore.jks
storePassword=...
keyAlias=lodestone
keyPassword=...
```

CI (`.github/workflows/release.yml`) builds on every push to `main`, verifies that the APK contains the arm64 engine binary and server payload, publishes `Lodestone-2.0.0.apk` plus a SHA-256 file, and creates the `v2.0.0` release. Repository secrets:

- `KEYSTORE_BASE64`
- `KEYSTORE_PASSWORD`
- `KEY_ALIAS`
- `KEY_PASSWORD`

## Project layout

```
app/src/main/java/com/cococopi/lodestone/
  MainActivity.kt          single activity, Compose entry point
  LodestoneApplication.kt  process start, repository init
  data/Repo.kt             state, lifecycle, logging, ping polling, persistence
  engine/Engine.kt         install, process launch, settings, plugins, snapshots
  model/Models.kt          worlds, add-ons, backups, app state
  net/StatusPing.kt        Minecraft Server List Ping client
  service/HostService.kt   foreground hosting service
  ui/                      shell, slabs, dialogs, theme
app/src/main/assets/
  server.zip               Cuberite server payload (plugins, prefabs, protocol data)
  settings.template.ini    validated engine configuration template
app/src/main/jniLibs/arm64-v8a/
  libcuberite.so           Android arm64 Cuberite executable
```

World instances live in `filesDir/instances/<id>`; snapshots live in `filesDir/backups/<id>`.

## Engine attribution

The bundled server is [Cuberite](https://cuberite.org/), licensed under the GNU GPLv3. The Android arm64 build is produced by the Cuberite project. Source code is available at <https://github.com/cuberite/cuberite>. The Cuberite license and third-party notices travel with the engine payload extracted from `server.zip`.

Lodestone itself is an independent project. It is not an official Minecraft product and is not approved by or associated with Mojang or Microsoft.
