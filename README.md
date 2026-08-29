# Google Play Music Recovery

Recover the library metadata and play counts left behind by the discontinued Google Play Music Android app.

This is a small, read-only Android utility designed for old phones that still contain a Google Play Music library. It does not require root access, USB debugging, a working USB port, or an internet connection. The APK and recovered ZIP can be moved wirelessly with Bluetooth.

## What it recovers

Each exported track includes:

- track ID
- title
- artist
- album
- play count

The resulting ZIP contains both CSV and JSON versions of the library.

`LastPlayDate` is not available through the Google Play Music content provider and therefore cannot be recovered by this method.

## Before you begin

Treat the old phone as the only surviving copy of the data.

1. Put the phone in **airplane mode** before opening Google Play Music.
2. Do not update or uninstall Google Play Music.
3. Do not clear its cache or app data.
4. Do not factory-reset the phone.
5. If needed, manually re-enable Bluetooth after entering airplane mode.

The method only works when the old Google Play Music database is still present. Merely having the app installed is not enough after a wipe or data reset.

## Use the APK

1. Download the APK from this repository's [Releases](../../releases) page on another device.
2. Transfer it to the old Android phone using Bluetooth or a microSD card.
3. Allow installation from unknown sources when Android prompts you.
4. While still offline, open Google Play Music once and confirm that the old library appears.
5. Open **GPM Recovery**.
6. Tap **Recover library to ZIP**.
7. Choose a destination in Android's system file picker, preferably a microSD card or normal shared-storage folder.
8. Transfer the resulting ZIP to a computer and open the CSV in a spreadsheet application.

No storage permission is required because Android's own file picker creates the ZIP at the location you choose.

## Privacy and safety

- No network permission
- No root access
- No account access
- No writes to the Google Play Music database
- No background service
- No analytics or telemetry
- No device identifiers in the export

The app performs one read-only query against Google Play Music's historical Android content provider:

```text
content://com.google.android.music.MusicContent/audio
```

It requests only `_id`, `title`, `artist`, `album`, and `playCount`, then writes those rows to the ZIP selected by the user.

## Compatibility

The app targets Android 8-era behavior and has a minimum Android version of 6. It has been confirmed against legacy Google Play Music installations on:

- Samsung Galaxy S9, Android 10 / One UI 2.0
- Samsung Galaxy S7, Android 8.0

Different Google Play Music releases may expose different provider behavior. A successful export depends on the app's database still containing the old library.

## Troubleshooting

### Google Play Music returned no library

Open Google Play Music once while offline, wait for the library to appear, then return to GPM Recovery and retry.

### The export contains only a few local tracks

The phone may have been wiped or Google Play Music's data may have been cleared before the cloud library was synchronized again. This tool cannot reconstruct records that are no longer in the on-device database.

### Installation is blocked

Android may require you to enable **Install unknown apps** for the app used to open the APK, such as Files or Bluetooth.

## Build from source

Requirements:

- JDK 17
- Android SDK platform 35

Build the debug APK:

```bash
./gradlew assembleDebug
```

The APK will be written to:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## Why this exists

Google Play Music was discontinued, but some old Android phones still retain its private library database. Directly copying that database normally requires root access or a privileged backup. Older Google Play Music versions also exposed a read-only Android content provider. This utility uses that interface to recover the useful library fields without modifying the phone or its music data.

## License

[MIT](LICENSE)
