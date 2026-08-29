# Changelog

## 2.0.0

- Preserve the original clean library recovery.
- Add opt-in extended, read-only provider field discovery and export.
- Check historical playback-related provider routes without modifying app data.
- Add installed Google Play Music APK export for private interoperability and schema analysis.
- Exclude device identifiers, account names, and private file paths from generated reports.
- Document that `playCount` is provider-exposed and may not be a complete lifetime total.

## 1.0.0

- Initial read-only recovery of track ID, title, artist, album, and provider-exposed play count.
