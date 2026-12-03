# Paper

A quiet, ad-free home screen for Fire TV, and the adb scripts that turn off Amazon's ads and tracking.

![Paper's screensaver at night: the day's sun path with the moon in its real phase, the time, and the song playing](docs/images/screensaver-night.png)

Fire TV's home screen is an ad surface. The banner and Sponsored tiles arrive from Amazon's servers in the same response as the rest of the page, so no setting or DNS block removes them ([trace](docs/home-screen-ads.md)). Fire OS can't be replaced either. The bootloader is locked and firmware must be signed by Amazon.

So Paper replaces the home screen from inside the rules. It is a small Kotlin and Jetpack Compose app. An accessibility service hands it every Home press. Shell scripts turn off Amazon's ad and telemetry apps over adb. It costs nothing, and every step can be undone.

Built and tested on an Insignia F50 Fire TV with Fire OS 8.1.

## Screens

| Home | Home, dark |
|---|---|
| ![Paper home screen in the light theme](docs/images/home-light.png) | ![Paper home screen in the dark theme](docs/images/home-dark.png) |
| **Screensaver, day** | **Screensaver, night** |
| ![Screensaver at midday with the sun at the top of its path](docs/images/screensaver-day.png) | ![Screensaver at night with the moon and now playing](docs/images/screensaver-night.png) |

## What it does

- **One list.** Pinned apps and HDMI inputs, most recent first. Hold OK on anything to pin it.
- **HDMI inside Paper.** Fire OS reserves its input switcher for Amazon-signed apps. Paper plays each input in its own `TvView` instead.
- **Sun path screensaver.** Today's sun curve with sunrise and sunset, computed on the TV from NOAA formulas. At night the moon shows its real phase.
- **Now playing.** Song, artist and a thin progress line from any music app's media session.
- **Quick actions.** Theme, Fire TV settings, Wi-Fi, the clock, and a switch to another launcher.

## Design

Paper reads like a printed page. Warm off-white or warm black, a Newsreader serif for titles and IBM Plex Mono for small labels. Hairline rules replace boxes. One burnt-orange marker shows focus. The only other color is the warm sun and the cool moon.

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

`catalog`, `home` and `sky` are plain Kotlin with no Android imports. Android lives behind small interfaces in `platform`. Unit tests cover the pure logic, from pins and recency to sunrise times checked against published tables.

Nothing polls. The Home redirect reacts to window events. The screensaver redraws once a minute, and once a second only while a song plays (0 to 6% CPU).

## How Home reaches Paper

Fire OS ignores the default launcher setting, and the Home key never reaches an accessibility key filter. `HomeButtonService` watches window changes in Amazon's launcher package and reads nothing on screen. When Amazon's home appears and is still in front 500 ms later, it opens Paper. Amazon's Settings menu lives in the same package, so opening Settings cancels the redirect.

More of what Fire OS allows and blocks is in [docs/fire-os-notes.md](docs/fire-os-notes.md).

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

The release build is signed with the debug key, which is enough for sideloading. The screensaver's location is set in `ClockDream.kt` (San Francisco).

## License

MIT. Newsreader and IBM Plex Mono are under the SIL Open Font License, and the Lucide icons under ISC. Their licenses are in [paper/licenses](paper/licenses).
