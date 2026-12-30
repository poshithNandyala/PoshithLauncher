# Poshith Launcher

> I built this launcher for my own personal use: to stay focused and spend less time on my phone. If you find it interesting, feel free to download it and use it.

A minimal, ad-free Android launcher with a text-only home screen, a daily quote, **Deep Focus** and a private daily plan.

**[⬇ Download the latest APK](https://github.com/poshithNandyala/PoshithLauncher/releases/latest)**

## Features

### Today

Tap **today** next to **deep focus**. Start with one real customer or career action. Tap the first action to edit your morning plan. The six actions track work, making something useful, choosing how to respond, physical care, connection and sleep.

**Today → Reminders → Enable daily alerts** turns on eight local notifications. Grant notification permission when prompted. Tap **Allow precise timing** if shown, then return and use **Send a test notification**. The launcher schedules its own prompts. You do not need a calendar, a separate alarm app or a network connection.

| Local time | Daily prompt |
| --- | --- |
| 7:30 AM | Plan up to three actions. Start with what someone else can see or use. |
| 11:00 AM | What have I produced so far? |
| 1:30 PM | What am I avoiding because of uncertainty or fear? |
| 3:15 PM | Have I spoken to a potential customer? |
| 5:00 PM | How am I taking care of my body? |
| 7:30 PM | Am I connecting with someone or looking for a distraction? |
| 9:00 PM | What guided my choices today? |
| 10:15 PM | Review the day and choose tomorrow’s first action. |

Tap a notification to open its exercise. The latest replaces the previous alert. **Reminders** also offers three reflections, the full routine including meals and wind-down, and individual time and on/off controls. The three-reflection option keeps the morning plan and evening review. Sunday’s evening review includes a weekly review. Written plans are notes, so change alert times under **Reminders**.

- **Evening journal** brings together check-ins, five questions and tomorrow’s plan. The score starts fresh at local midnight. **History** lets you revisit, edit or delete a date. Entries save on this device as you type.
- **Mission** starts a seven-day business experiment. Track 20 conversations, one test, a first paying customer, 12 exercise sessions, four published pieces and four weekly reviews per calendar month. A sale is an aspiration. Tap + or − to record actual activity for the displayed date.
- **Pause an urge** lets you name a trigger, notice the thought, choose an alternative and start ten minutes of Deep Focus. The morning plan includes an if–then response to rehearse.
- **Reset** offers a full day of deeper exercises today or tomorrow. Use it once a year or when you want to reconsider your direction. It changes that day’s questions at the same enabled times. If you already wrote your morning answers elsewhere, open **Evening synthesis** directly. The regular prompts resume the next day.

The one-day structure draws on [Dan Koe’s original essay](https://letters.thedankoe.com/p/how-to-fix-your-entire-life-in-1). The recurring routine is a personal adaptation. The choice exercise draws on [ACT processes](https://contextualscience.org/the_six_core_processes_of_act) and [research on if–then plans](https://doi.org/10.1080/10463283.2024.2334563).

### Deep Focus mode
- Start in one tap: the **◉ deep focus** button on the home screen, the **Quick Settings tile**, or Settings → Deep focus. Long-press the home button to pick a duration (15 min – 4 h).
- Only **Phone**, **Messages** and up to **5 apps you choose** can be opened. Any other app is covered instantly and replaced by the focus timer.
- Deep Focus requests Do Not Disturb and snoozes eligible notifications from blocked apps until the scheduled end on Android 8+. Android 7 keeps them in the shade. Your device’s other Do Not Disturb rules may also apply.
- **Today** stays accessible on the timer. A new daily prompt appears there for up to 30 minutes, even when Do Not Disturb silences the notification. Opening a check-in keeps the session running.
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
- No ads or tracking.

## Install

1. Download `PoshithLauncher.apk` from [Releases](https://github.com/poshithNandyala/PoshithLauncher/releases/latest) and install it.
   If Play Protect blocks the install, install over USB with `adb install PoshithLauncher.apk`.
2. Set Poshith Launcher as your default home app.
3. For the daily plan, enable notifications in **Today → Reminders**. On Android 12+, allow **Alarms & reminders** for precise timing. Without it, Android may delay prompts and the end-of-session alarm. These are notifications and respect sound settings. Keep using your normal wake-up alarm.
4. For Deep Focus, allow **Accessibility** and **Notification access** when asked.
   On Android 13+, if the Accessibility switch is greyed out: App info → ⋮ → **Allow restricted settings**.
5. If the phone delays alerts or stops the blocker, check the launcher's battery restrictions. Open the launcher again after a force stop or a change to alarm access.

## Permissions and privacy

- **Accessibility:** used only for double tap to lock and, during Deep Focus, to see which app is in front so blocked apps can be replaced by the timer.
- **Notification access / Do Not Disturb:** used only during Deep Focus to silence and hide notifications from apps you didn't allow.
- **Daily entries** stay in the app’s private no-backup directory. Uninstalling or clearing app data removes them. The app never sends journal entries to a server or includes them in notifications. Anyone using your unlocked phone can open the journal.
- **Notifications** display built-in questions with secret lock-screen visibility. **Alarms & reminders** schedule prompts and the end of Deep Focus. An optional daily wallpaper uses the network.

## Build

```
./gradlew testDebugUnitTest lintDebug assembleRelease
```
Requires JDK 17. Release signing reads `keystore.properties` (not included); without it the build is signed with the debug key.

## Thank you

A huge thank you to **[Tanuj](https://github.com/tanujnotes)** for creating [Olauncher](https://github.com/tanujnotes/Olauncher) and sharing it as open source. Poshith Launcher is built on top of his clean, thoughtful work; without it, this project wouldn't exist.

Thanks also to everyone who has contributed code, translations and bug reports to Olauncher over the years. Their work lives on here too.

## License

Fork of [Olauncher](https://github.com/tanujnotes/Olauncher) by Tanuj, licensed under [GNU GPLv3](https://www.gnu.org/licenses/gpl-3.0.en.html). This project is also GPLv3.
