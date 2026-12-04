# Paper

An ad-free home screen for Fire TV, and adb scripts that turn off Amazon's ads and tracking.

![Paper's screensaver at night, with the sun path, the moon, the time and the current song](docs/images/screensaver-night.png)

Fire TV's home screen shows ads. The banner and Sponsored tiles come from Amazon's servers in the same response as the rest of the page, so no setting or DNS block removes them ([details](docs/home-screen-ads.md)). Fire OS can't be replaced. The bootloader is locked and firmware must be signed by Amazon.

Paper is a Kotlin and Jetpack Compose app that replaces the home screen. An accessibility service opens it when Home is pressed. Shell scripts disable Amazon's ad and telemetry apps over adb. Every change can be undone.

Built and tested on an Insignia F50 Fire TV with Fire OS 8.1.

## Screens

| Home | Home, dark |
|---|---|
| ![Paper home screen in the light theme](docs/images/home-light.png) | ![Paper home screen in the dark theme](docs/images/home-dark.png) |
| **Screensaver, day** | **Screensaver, night** |
| ![Screensaver at midday with the sun at the top of its path](docs/images/screensaver-day.png) | ![Screensaver at night with the moon and now playing](docs/images/screensaver-night.png) |

## What it does

- Lists pinned apps and HDMI inputs, most recently used first. Hold OK to pin or unpin.
- Plays HDMI inputs in its own `TvView`, because Fire OS limits its input switcher to Amazon-signed apps.
- Has a screensaver with today's sun path and sunrise and sunset times, computed on the TV with NOAA formulas. At night it shows the moon's current phase.
- Shows the song, artist and progress from any music app's media session on the screensaver, and keeps the TV on while the song plays.
- Has side buttons for theme, Fire TV settings, Wi-Fi, the screensaver and switching launchers.

## Design

Paper uses an off-white or near-black background, Newsreader for titles and IBM Plex Mono for small labels. Rows are separated by thin lines. An orange bar marks the focused row. The sun and moon are the only other colors.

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

`catalog`, `home` and `sky` have no Android imports. Android code is in `platform`, behind small interfaces. Unit tests cover pins, ordering, greetings, scrolling, song progress, and sunrise and sunset times checked against published values.

The Home redirect runs on window events. The screensaver redraws once a minute, or once a second while a song plays (0 to 6% CPU).

## How Home reaches Paper

Fire OS ignores the default launcher setting, and the Home key never reaches an accessibility key filter. `HomeButtonService` watches window changes in Amazon's launcher package. It can't read screen content. When Amazon's home appears and is still in front 500 ms later, it opens Paper. Amazon's Settings menu is in the same package, so opening Settings cancels the redirect.

Other Fire OS findings are in [docs/fire-os-notes.md](docs/fire-os-notes.md).

## Debloat scripts

```bash
export TV=192.168.1.50:5555   # the TV's address, from Settings > My Fire TV > About > Network
./validate.sh                 # read-only: what depends on each app
./debloat.sh                  # preview, changes nothing
./debloat.sh apply            # disable ad and telemetry apps, set privacy settings
./debloat.sh status
./debloat.sh restore          # undo everything
```

`debloat.sh apply` checks the TV's health before and after. Optional groups are `WITH_RECS=1` (recommendations), `WITH_OTA=1` (system updates) and `WITH_DNS=1` (AdGuard private DNS, checked by `check-dns.sh`). Read the [DNS deadlock note](docs/fire-os-notes.md#a-dns-deadlock-after-power-loss) before using `WITH_DNS`. Fire OS protects four telemetry packages from being disabled.

## Build and install

Needs JDK 21, the Android SDK and adb. On the TV, turn on Settings > My Fire TV > Developer Options > ADB Debugging.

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

To go back to Amazon's home and screensaver:

```bash
adb -s "$TV" shell settings delete secure enabled_accessibility_services
adb -s "$TV" shell settings put secure screensaver_components com.amazon.ftv.screensaver/.app.services.ScreensaverService
adb -s "$TV" shell settings put secure screensaver_default_component com.amazon.ftv.screensaver/.app.services.ScreensaverService
```

The release build is signed with the debug key for sideloading. The screensaver's location is set in `ClockDream.kt` (San Francisco).

## License

MIT. Newsreader and IBM Plex Mono are under the SIL Open Font License, and the Lucide icons under ISC. Their licenses are in [paper/licenses](paper/licenses).
