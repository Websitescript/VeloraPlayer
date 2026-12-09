# Velora - video player

Android video player built on the VLC engine (libVLC): plays practically every format and keeps seeking,
the progress bar and playback speed working on MKV files.

- Home opens on the **Folders** view; Videos tab with Continue watching; resume-last-played button
- Flat dark/light design. **Settings**: theme colour (presets + your own #RRGGBB code - changes the theme only),
  app icon choice (Blue default, Lime 1, Lime 2), skip step, hold-to-speed
- Player: double-tap sides to skip, double-tap centre to pause/play, swipe left for brightness / right for volume
  (up to 200%, shows %), hold for fast-forward speed (configurable), speed stepper with -/+ 0.05x and a 1.75x button,
  subtitles + audio tracks, aspect ratio, screenshots, play as audio (notification controls), PiP, lock, rotate,
  sleep timer, repeat, battery + clock, full video title, resume where you left off
- Opens from Files, Photos, Share menu and "Open with"

## Build
Upload this folder to a GitHub repo and run **Actions -> Build APK**. The APK is in the `Velora-APK` artifact.
Package id `com.velora.player`; a fixed signing key is included so later builds install as updates.
