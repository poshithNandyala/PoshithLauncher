# Poshith Launcher

> I built this launcher for my own personal use: to stay focused and spend less time on my phone. If you find it interesting, feel free to download it and use it.

A minimal, ad-free Android launcher built for focus: a clean text-only home screen, a daily quote that makes you think, and a **Deep Focus** mode that actually locks distractions out.

**[⬇ Download the latest APK](https://github.com/poshithNandyala/PoshithLauncher/releases/latest)**

## Features

### Deep Focus mode
- Start in one tap: the **◉ deep focus** button on the home screen, the **Quick Settings tile**, or Settings → Deep focus. Long-press the home button to pick a duration (15 min – 4 h).
- Only **Phone**, **Messages** and up to **5 apps you choose** can be opened. Any other app is covered instantly and replaced by the focus timer.
- Notifications from other apps are silenced (Do Not Disturb) and hidden from the shade until the session ends, then they come back. Calls and alarms still ring; your allowed apps still alert.
- Back and Home lead back to the timer. The session survives reboots and ends on its own.
- **Emergency exit:** press and hold the timer for 60 seconds (configurable up to 10 minutes, never less). Letting go resets the countdown.

### Daily quote
- 1,000+ curated quotes and practical daily lessons on mindset, philosophy, the subconscious, business, money, relationships, health, discipline and learning, with the author's name.
- Shown under the date and on the Deep Focus screen. Topics are mixed so the same theme never shows two days in a row.
- Changes automatically every 12 h, 24 h (default), 2 days, 3 days or a week.

### Launcher
- Search-only app drawer (on by default): no app list until you type. Can be turned off.
- Up to 8 text-only home apps, swipe gestures, hidden apps, renaming, double tap to lock.
- Light/dark themes, optional daily wallpaper, screen time on the home screen.
- No ads, no tracking, no external links.

## Install

1. Download `PoshithLauncher.apk` from [Releases](https://github.com/poshithNandyala/PoshithLauncher/releases/latest) and install it.
   If Play Protect blocks the install, install over USB with `adb install PoshithLauncher.apk`.
2. Set Poshith Launcher as your default home app.
3. For Deep Focus, allow **Accessibility** and **Notification access** when asked.
   On Android 13+, if the Accessibility switch is greyed out: App info → ⋮ → **Allow restricted settings**.
4. On realme/OPPO/Xiaomi and similar phones, set the app's battery usage to **No restrictions** so the blocker isn't killed.

## Permissions and privacy

- **Accessibility:** used only for double tap to lock and, during Deep Focus, to see which app is in front so blocked apps can be replaced by the timer.
- **Notification access / Do Not Disturb:** used only during Deep Focus to silence and hide notifications from apps you didn't allow.
- Nothing is collected, stored remotely or shared. Nothing leaves your device.

## Build

```
./gradlew assembleRelease
```
Requires JDK 17. Release signing reads `keystore.properties` (not included); without it the build is signed with the debug key.

## Thank you

A huge thank you to **[Tanuj](https://github.com/tanujnotes)** for creating [Olauncher](https://github.com/tanujnotes/Olauncher) and sharing it as open source. Poshith Launcher is built on top of his clean, thoughtful work; without it, this project wouldn't exist.

Thanks also to everyone who has contributed code, translations and bug reports to Olauncher over the years. Their work lives on here too.

## License

Fork of [Olauncher](https://github.com/tanujnotes/Olauncher) by Tanuj, licensed under [GNU GPLv3](https://www.gnu.org/licenses/gpl-3.0.en.html). This project is also GPLv3.
