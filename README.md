# SKAR_android_worklog

A timestamp log for Android. Tap + to record the current moment with a short
note and, if you like, your location. Entries are listed by day and can be
filtered.

## Features

- Entries listed newest first under day headers ("Today", "Yesterday", then
  the date) that stay visible while you scroll.
- The + button opens a new entry stamped with the moment you tapped it. The
  keyboard opens straight away, so you can start typing.
- Change an entry's date and time, or reset it to now.
- Time tasks without a running clock: tap **Start** instead of Save to begin
  a task, then **End** when it's done. Running tasks stay pinned above the
  list with their End button, and ended tasks show their end time and
  duration (for example "→ 11:40 · 2h 28m"). An accidental End can be undone,
  and the end time can be edited later. Nothing ticks in the background.
- Optional "Include location" checkbox that attaches your GPS/network
  position. If you save before the position is found, it's attached when it
  arrives (up to 30 seconds). Tap the coordinates to open them in a map app.
- Filter as you type: words match the start of words in notes ("meet" finds
  "meeting"), and the matches are highlighted. You can also filter by date
  range and by entries that have a location.
- Tap an entry to edit or delete it.
- Settings: language (English, Lithuanian or the phone's), Light, Dark or
  System theme, optional wallpaper colors (Android 12+), 24-hour, 12-hour or
  system time format, show seconds, Today/Yesterday labels, preset or custom
  date formats, and whether location is ticked by default.
- Fast with large logs: the list loads in pages, and filtering uses a
  full-text index.

Built with Jetpack Compose (Material 3), Room, Paging 3 and DataStore.
Requires Android 8.0 (API 26) or newer.

## Download

Get `SKAR_android_worklog.apk` from the [Releases](../../releases) page and open it on your
phone. You may need to allow installing apps from your browser or file
manager.

## Requirements to build

- Android Studio (Koala or newer), **or** command-line: JDK 17 and the
  Android SDK (compileSdk 34) with `ANDROID_HOME` set / `local.properties`
  pointing at it.
- This repository does not include `local.properties` (it's machine-specific
  and gitignored). Opening the project in Android Studio generates it
  automatically. For command-line builds, create it yourself:

  ```bash
  echo "sdk.dir=/path/to/Android/Sdk" > local.properties
  ```

## Build & install

```bash
./gradlew assembleDebug
./gradlew installDebug   # with a device/emulator connected
```

To build the release APK (`app/build/outputs/apk/release/SKAR_android_worklog.apk`):

```bash
./gradlew assembleRelease
```

The release APK is signed with the Android debug key, so it installs without
any extra setup. A copy built on a different computer is signed with that
computer's debug key and won't install as an update over this one.

## Run unit tests

```bash
./gradlew testDebugUnitTest
```

The tests cover grouping entries by local calendar day, the time and date
formatting settings (including rejecting invalid custom patterns), and turning
typed filter text into a safe full-text query.

## Using the app

1. Tap **+**. The entry is stamped with the current time and the keyboard
   opens.
2. Type a note. To change the time or date, tap the big time or the date
   below it, or tap **Now** to reset.
3. Tick **Include location** if you want the position saved too. Allow
   location access the first time you're asked.
4. Tap **Save**. The entry appears in the list under today's header.
5. To find entries, tap the search icon and type. Use the chips to limit by
   date range or to entries with a location. Press back to close the filter.
6. Tap an entry to edit it, or use the trash icon to delete it.
7. Open **Settings** (gear icon) to choose the theme and the time and date
   formats.

## License

Licensed under the [GNU General Public License v3.0](LICENSE).
