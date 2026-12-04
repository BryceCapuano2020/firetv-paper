# Fire OS notes

What Fire OS 8.1 allows and blocks, found while building Paper on an Insignia F50 (model AFTHY7ABBA, Fire OS 8.1.8.5, Android 11). Each finding was checked on the TV.

## The home screen

Fire OS ignores the Android default-launcher setting. Amazon's `com.amazon.tv.launcher` always handles Home.

The Home key never reaches an accessibility key filter. Fire OS consumes it first. Amazon's own Home broadcasts (`amazon.intent.action.HOME_PRESSED` and the `homekey` close-system-dialogs reason) need Amazon-signed permissions.

What works is watching window changes. `HomeButtonService` listens to `TYPE_WINDOW_STATE_CHANGED` from `com.amazon.tv.launcher` only, with no screen reading. When `HomeActivity` appears it waits 500 ms. If Amazon's home is still the latest launcher window, it opens Paper. Amazon's main Settings menu is `MainSettingsActivity` in the same package, so opening it cancels the redirect and Settings stays usable.

Paper opens Settings by explicit component. The `MAINSETTINGS` intent filter has no `DEFAULT` category, so the implicit intent never resolves. The fallback route passes through Amazon's home first and raced the redirect.

Force-stopping Paper unbinds its accessibility service. Re-enable it with the `settings put` command in the README.

## Home latency

Home to Paper takes 1 to 5 seconds on a TV that has been running for a while. Amazon's home resumes in 0.1 to 0.3 s, but its window event arrives 0.2 to 4.5 s later.

The cause is memory. The TV has 1.8 GB of RAM and keeps about 400 MB in swap after a day of use, so the Amazon launcher is swapped out while another app runs. DNS made no difference. Disabling seven unused Amazon apps moved swap by about 10 MB and the median press time not at all. A restart brings Home back under one second.

## HDMI inputs

Fire OS locks its own input switching:

- Live TV redirects passthrough intents to its settings screen.
- `tvinput://tunenow` needs `com.amazon.tv.permission.TUNE_INPUT`, a `signature|amazon` permission.
- The Inputs screen needs `LAUNCH_INPUTS`, a `signature|privileged` permission.

Any app can still host a `TvView` and tune it to `TvContract.buildChannelUriForPassthroughInput(inputId)`. Paper lists HDMI inputs from `TvInputManager` and plays them in its own `InputActivity`. The screen stays on while the input reports video, so the screensaver never covers live HDMI.

## Sleep during music

Fire OS ends any screensaver 14 minutes after the last remote press (`sleep_timeout`), even while music plays. A screensaver can't hold the TV awake: Android ignores screen wake locks while dreaming. Paper's screensaver sets `sleep_timeout` to -1 while a song plays and puts it back a minute after the music stops. This needs `WRITE_SECURE_SETTINGS`, granted over adb.

## Ads

The banner and Sponsored tiles come from Amazon's servers inside the same response as the rest of the home screen. No setting, feature flag or separate request turns them off. The full trace is in [home-screen-ads.md](home-screen-ads.md).

Four packages are protected and refuse `pm disable-user`: `ftvads.deeplinking`, `device.metrics`, `device.crashmanager` and `device.logmanager`.

`pact_usage_collection_enabled` resets to 1 at every boot.

## Blocking all Amazon traffic

A NetGuard local-VPN firewall blocked every Amazon process. In the measurements no Amazon connection was ever established. It was rolled back after four days because the cost was too high:

- Prime Video, voice search and app updates stopped working.
- Fire OS's Wi-Fi watchdog bounced Wi-Fi whenever its HTTP check failed. The workaround was `settings put system smartconn_status enabled`.
- The time service runs as uid 1000 and syncs from `ftv-smtv.ntp-fireos.com` and `kindle-time.amazon.com`. Blocking uid 1000 stopped time sync.

## A DNS deadlock after power loss

Strict private DNS over TLS to AdGuard can lock the TV offline. After a power cut the clock resets to an old date. AdGuard's certificate then looks not yet valid, so DNS fails. With no DNS the time service cannot reach its servers, so the clock never recovers.

Private DNS is back on `opportunistic`, the Fire OS default. The debloat script sets AdGuard only with `WITH_DNS=1` for this reason.

## Network adb

Network adb turns off on every reboot. Turn it back on from Settings, My Fire TV, Developer Options, ADB Debugging. Holding the mic button and saying "Open Settings" gets there from any screen.
