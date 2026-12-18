# Paper

Ad-free Fire TV home screen and screensaver (Kotlin, Compose), plus adb scripts that disable Amazon ad and telemetry apps. Tested on an Insignia F50, Fire OS 8.1.

![Paper's screensaver at night, with the sun path, the moon, the time and the current song](docs/images/screensaver-night.png)

## Screens

| Home | Home, dark |
|---|---|
| ![Paper home screen in the light theme](docs/images/home-light.png) | ![Paper home screen in the dark theme](docs/images/home-dark.png) |
| **Screensaver, day** | **Screensaver, night** |
| ![Screensaver at midday with the sun at the top of its path](docs/images/screensaver-day.png) | ![Screensaver at night with the moon and now playing](docs/images/screensaver-night.png) |

## Features

- Pinned apps and HDMI inputs, most recent first. Hold OK to pin.
- Screensaver with sun path, moon phase, clock and current song.
- Side buttons: theme, settings, Wi-Fi, screensaver, launcher switch.

## Architecture

```
paper/app/src/main/java/dev/paper/home/
  catalog/      models and ports: Destination, Navigator, PaperPreferences
  home/         home screen state: pins, recency, greeting
  sky/          sun altitude and moon phase
  ui/           Compose screens and theme
  screensaver/  the clock dream and now playing
  platform/     Android adapters: app and HDMI catalogs, navigator, Home redirect
  MainActivity  wiring
```

`catalog`, `home` and `sky` have no Android imports.

[Fire OS notes](docs/fire-os-notes.md). [Home screen ads](docs/home-screen-ads.md).

## Debloat scripts

```bash
export TV=192.168.1.50:5555   # the TV's address, from Settings > My Fire TV > About > Network
./validate.sh                 # read-only: what depends on each app
./debloat.sh                  # preview, changes nothing
./debloat.sh apply            # disable ad and telemetry apps, set privacy settings
./debloat.sh status
./debloat.sh restore          # undo everything
```

Optional groups: `WITH_RECS=1` recommendations, `WITH_OTA=1` system updates, `WITH_DNS=1` AdGuard DNS (read the [DNS deadlock note](docs/fire-os-notes.md#a-dns-deadlock-after-power-loss) first).

## Build and install

Needs JDK 21, the Android SDK and adb. Turn on ADB Debugging on the TV.

```bash
adb connect "$TV"
cd paper && ./gradlew testDebugUnitTest assembleRelease
adb -s "$TV" install -r app/build/outputs/apk/release/app-release.apk
adb -s "$TV" shell appops set dev.paper.home GET_USAGE_STATS allow
adb -s "$TV" shell pm grant dev.paper.home android.permission.WRITE_SECURE_SETTINGS
adb -s "$TV" shell cmd notification allow_listener dev.paper.home/dev.paper.home.platform.NowPlayingListener
adb -s "$TV" shell settings put secure enabled_accessibility_services dev.paper.home/dev.paper.home.platform.HomeButtonService
adb -s "$TV" shell settings put secure accessibility_enabled 1
adb -s "$TV" shell settings put secure screensaver_components dev.paper.home/dev.paper.home.screensaver.ClockDream
adb -s "$TV" shell settings put secure screensaver_default_component dev.paper.home/dev.paper.home.screensaver.ClockDream
```

Restore Amazon's home and screensaver:

```bash
adb -s "$TV" shell settings delete secure enabled_accessibility_services
adb -s "$TV" shell settings put secure screensaver_components com.amazon.ftv.screensaver/.app.services.ScreensaverService
adb -s "$TV" shell settings put secure screensaver_default_component com.amazon.ftv.screensaver/.app.services.ScreensaverService
```

## License

MIT. Newsreader and IBM Plex Mono are under the SIL Open Font License, and the Lucide icons under ISC. Their licenses are in [paper/licenses](paper/licenses).
