# One UI Now Bar – Plus (v2.0)

Installs next to the first version (applicationId `com.nowbar.plus`). Galaxy J8 / Android 10, no root, Kotlin, no third-party libraries.

**Status:** written without an Android SDK or device, so it has not been compiled or run by the author. If the GitHub build
shows `e: file:///...` errors, send them and they will be fixed.

## What's new
- **Always-on display** (`AodActivity`): full-screen clock, date, thought and the Now Bar pill over your theme/background,
  kept awake with screen-on, optional dimming, burn-in shifting and a timeout.
- **Thoughts**: 10,000 built-in (changes every 1 h by default; presets or any custom minutes; Next / Shuffle), plus your own
  (type or import a .txt, one per line). Built-in lines are combinations of 300 hand-written parts (`tools/gen_thoughts.py`).
- **Positions**: clock, thought and pill each Top / Center / Bottom, aligned left/center/right.
- **Themes**: 8 presets + custom background (solid, gradient, your own picture), text/accent/pill colours, pill opacity and
  roundness, 5 fonts, live preview.
- **Clean tabbed menu**: Home · Display · Thoughts · Themes · Now Bar · Tools · About (credits).

## Animated background notes
- A selected MP4 loops silently behind the AOD clock and Now Bar while the AOD activity is visible. Playback pauses when the activity pauses and stops when it closes. Video uses more battery than a still background; use a short, low-resolution clip on the Galaxy J8.
- Android does not provide ordinary apps with a way to display another live-wallpaper service's running animation as a background surface. **Use current phone wallpaper** therefore imports a still snapshot of the currently visible system wallpaper; it cannot mirror its ongoing animation.

## Limits (Android 10)
Apps cannot draw over or replace Samsung's secure lock screen, and this one never tries. The display is a normal
`showWhenLocked` activity: no PIN pad, never dismisses the keyguard itself; any touch closes it and the real lock screen is
underneath. Samsung's built-in Always-On Display cannot be replaced; this runs by keeping the screen on, which uses battery.

## Build
GitHub: upload everything (including `.github/workflows/build.yml`), wait for the run, then download `app-debug.apk`
from the repo's **Releases** page. Android Studio: Open ▸ Build ▸ Build APK(s). CLI: `gradle wrapper --gradle-version 8.2`
then `./gradlew assembleDebug` / `assembleRelease`.

## Test on the phone
1. Home tab: grant the 4 items. 2. Display tab ▸ "Test it now". 3. Lock the phone, wake it: the display should open;
touch it and confirm the normal lock screen and unlock still work. 4. Start the stopwatch (Tools) and check the pill shows.
