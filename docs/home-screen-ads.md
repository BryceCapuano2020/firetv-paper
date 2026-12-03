# How ads reach the Fire TV home screen

Research done on the Insignia F50 (AFTHY7ABBA, Fire OS 8.1.8.5, launcher 7321874.1).
All of it read-only on the TV: app files copied off with `adb pull`, decompiled on the Mac with jadx 1.5.7,
then checked against the TV's live settings, logs and screenshots.

## Bottom line

The home-screen ads (the Featured Rotator banner and "Sponsored" tiles) are **decided on Amazon's servers and
sent inside the same response as the rest of the home screen.** The TV has no setting, feature flag, or
separate ad request that turns them off. Amazon's own Settings text says so: "When turned off, you will still see ads."

What the TV *does* control: autoplaying video and sound in the banner, ad tracking and measurement, and
ads outside the home screen (screensaver, popups, shopping), most of which `debloat.sh` handles.

## Evidence

| Question | Where it was answered | Answer |
|---|---|---|
| Where do home tiles come from? | `ItemRepository`, `MBPager`, log `Loading BrowseMenu from MB server` | One content service ("MB" = media browse); host is built at runtime (`getMediaBrowseServerUrl()`) |
| Are ads a separate request DNS could block? | `ItemRepository$getFromAdvertisements`, `FilledAdMBObject`, `SpecialOffersChannel` | No. `Advertisement` objects arrive inside the media-browse response and are drawn like any tile |
| What does the TV tell the server? | `MediaBrowseHttpUtils` (all `x-amzn-*` headers) | Locale, timezone, display/HDR, device mode, parental-control level, capabilities, weblab overrides. No ad opt-out header |
| Any capability that says "no ads"? | every `putCapability(...)` call | None. All are layout/feature capabilities (Burton templates, games tab, themes, ...) |
| Any feature flag that disables ads? | `com/amazon/tv/launcher/weblab/*`, ~70 weblab IDs | None. Ad-related ones only tune metrics, impression dedupe and redraw (`FTV_LAUNCHER_ADMANAGER_METRICS_REPORTING_WEBLAB_788756`, `FRAdImpressionDedupeFeature`, `LAUNCHER_NON_VISIBLE_AD_REDRAW_752918`) |
| What is the ad library? | `/system_ext/framework/com.amazon.ad_manager.sdk.jar` | Measurement only: impressions, MRC viewability, third-party trackers (`s.amazon-adsystem.com`, already DNS-blocked), reports to `unagi-{na,eu,fe}.amazon.com/.../com.amazon.fads.firetv.analytics...` |
| Which Android settings does the home screen read? | all `Settings.Secure/Global` reads in the launcher | See table below |
| What does the Settings app offer? | Settings app strings and setting handlers | Interest-based Ads, Featured Content video/audio autoplay, Ambient Experience, cookie preferences, Advertising ID reset |

### Settings the home screen reads that matter

| Key | Now | Effect |
|---|---|---|
| `global com.amazon.tv.settings.featured_item_video_enabled` | unset (= 1) | 0 = banner shows still images instead of autoplaying video |
| `global com.amazon.tv.settings.featured_item_video_volume` | unset (= 1.0) | 0.0 = banner video is silent |
| `secure limit_ad_tracking` | 1 (set by `debloat.sh`) | sent with metrics; already limited |
| `secure advertising_id` | set | sent with metrics |
| `secure store_mode_state` | unset (= 0) | sent as `x-amzn-device-mode`; retail demo mode. Not a safe lever |
| `global frozenMode` | disabled | freezes the nav menu; not an ad control |

The Settings app writes the two autoplay keys exactly as above (`VideoAutoplaySettingHandler`,
`AudioAutoplaySettingHandler`), and the home screen watches them live (`VideoPreviewEnabledObserver`). It also
saves them per profile and backs them up, so **changing them in the TV's menu is more durable** than `adb settings put`.

## Things ruled out

- **Disabling `com.amazon.media.recommendations`** (`WITH_RECS=1`): it's `FireTvNotificationService`, holds the system notification service
  (bound by `system_server`), runs in the shared `com.amazon.device.services` process, and only carries rows that apps post.
  It doesn't carry the sponsored tiles. Skip it.
- **`com.amazon.adep`**: a security monitor (bootloader analyzer, security events), not ads. Leave it alone.
- **`com.amazon.ftvads.deeplinking`**: a 9 KB stub that opens ad links; protected by Fire OS anyway.
- **Restarting the launcher** to drop cached ads: `am force-stop` refused ("protected package").
- **Blocking the media-browse server**: would blank the whole home screen.

## What's left that would help

1. **Featured Content autoplay off** (biggest visible improvement): Settings → Preferences → Featured Content →
   Allow Video Autoplay OFF, Allow Audio Autoplay OFF. The banner becomes still images.
2. **Cookie preferences**: Settings → Preferences → Privacy Settings → decline advertising cookies.
3. **Optional, privacy only**: block `unagi-na.amazon.com` (ad impression and usage reporting) with a custom rule in a free
   AdGuard DNS account. AdGuard's public DNS doesn't block it. It doesn't remove ads, and may affect other Amazon metrics.
4. **To remove the banner and Sponsored tiles entirely**, the only route is a different home screen app. That is why Paper exists.

## Reproduce

Copy the apps off the TV with `adb pull` (paths from `adb shell pm path <package>`), then decompile with `jadx -d src/<name> <name>.apk`.
The decompiled sources are Amazon's code and are not in this repository.
