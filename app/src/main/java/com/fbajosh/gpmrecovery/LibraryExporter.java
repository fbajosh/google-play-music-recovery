package com.fbajosh.gpmrecovery;

import android.content.Context;
import android.content.ContentResolver;
import android.database.Cursor;
import android.net.Uri;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipOutputStream;

final class LibraryExporter {
    private static final Uri AUDIO = Uri.parse("content://com.google.android.music.MusicContent/audio");
    private static final String[] STANDARD_COLUMNS = {"_id", "title", "artist", "album", "playCount"};

    // Known provider fields plus playback-adjacent names found in historical schemas/APIs.
    // Each is validated read-only before it is added to the final query.
    private static final String[] EXTENDED_CANDIDATES = {
            "audio_id", "SongId", "SourceType", "SourceId", "Domain", "Nid", "StoreId",
            "CanonicalName", "localCopyExists", "hasLocal", "hasRemote", "LocalCopyPathExists",
            "duration", "track", "DiscNumber", "Year", "Genre", "AlbumArtist", "Rating",
            "RatingTimestampMicrosec", "FileDate", "bookmark",
            "LastPlayDate", "lastPlayDate", "lastPlayed", "lastPlayedTimestamp",
            "recentTimestamp", "RecentTimestamp", "skipCount", "SkipCount",
            "fullyPlayedCount", "play_count"
    };

    private static final String[] HISTORICAL_ROUTES = {
            "recent", "history", "recentlyplayed", "recently_played",
            "playhistory", "play_history", "audio/recent"
    };

    private LibraryExporter() {}

    static String exportStandard(Context context, Uri destination) throws Exception {
        try (Cursor cursor = requireCursor(context.getContentResolver(), AUDIO, STANDARD_COLUMNS);
             ZipOutputStream zip = ZipExportUtils.openZip(context, destination)) {
            int rows = ZipExportUtils.writeCursorCsvAndJson(zip, cursor, "google-play-music-library");
            ZipExportUtils.writeText(zip, "README.txt",
                    "Recovered " + rows + " tracks from the Google Play Music content provider.\n" +
                    "Fields: track_id, title, artist, album, play_count.\n\n" +
                    "The provider-exposed play_count is preserved exactly as returned. It may represent a limited device, synchronization, or track-identity window rather than a complete lifetime count.\n");
            return "Recovery complete: " + rows + " tracks.\n\nThe ZIP was saved successfully.";
        }
    }

    static String exportExtended(Context context, Uri destination) throws Exception {
        ContentResolver resolver = context.getContentResolver();
        JSONObject report = new JSONObject();
        report.put("formatVersion", 2);
        report.put("exportedAt", new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ", Locale.US).format(new Date()));
        report.put("providerUri", AUDIO.toString());
        report.put("privacy", "No device identifier, account name, file path, or private app data is collected.");

        JSONArray acceptedReport = new JSONArray();
        JSONArray rejectedReport = new JSONArray();
        JSONArray routeReport = new JSONArray();
        List<String> accepted = new ArrayList<>(Arrays.asList(STANDARD_COLUMNS));
        for (String column : STANDARD_COLUMNS) acceptedReport.put(column);

        try (ZipOutputStream zip = ZipExportUtils.openZip(context, destination)) {
            try (Cursor standard = requireCursor(resolver, AUDIO, STANDARD_COLUMNS)) {
                int rows = ZipExportUtils.writeCursorCsvAndJson(zip, standard, "google-play-music-library");
                report.put("standardRowCount", rows);
            }

            for (String candidate : EXTENDED_CANDIDATES) {
                List<String> proposed = new ArrayList<>(accepted);
                proposed.add(candidate);
                try (Cursor ignored = requireCursor(resolver, AUDIO, proposed.toArray(new String[0]))) {
                    accepted.add(candidate);
                    acceptedReport.put(candidate);
                } catch (Throwable error) {
                    JSONObject rejected = new JSONObject();
                    rejected.put("column", candidate);
                    rejected.put("errorType", error.getClass().getName());
                    rejected.put("errorMessage", String.valueOf(error.getMessage()));
                    rejectedReport.put(rejected);
                }
            }

            try (Cursor extended = requireCursor(resolver, AUDIO, accepted.toArray(new String[0]))) {
                int rows = ZipExportUtils.writeCursorCsvAndJson(zip, extended, "google-play-music-extended-library");
                report.put("extendedRowCount", rows);
            }

            for (String route : HISTORICAL_ROUTES) {
                Uri uri = Uri.parse("content://com.google.android.music.MusicContent/" + route);
                JSONObject routeResult = new JSONObject();
                routeResult.put("uri", uri.toString());
                try (Cursor cursor = requireCursor(resolver, uri, STANDARD_COLUMNS)) {
                    String filename = "routes/" + route.replace('/', '-') + ".csv";
                    int rows = ZipExportUtils.writeCursorCsv(zip, cursor, filename);
                    routeResult.put("result", "success");
                    routeResult.put("rows", rows);
                    routeResult.put("file", filename);
                } catch (Throwable error) {
                    routeResult.put("result", "unsupported");
                    routeResult.put("errorType", error.getClass().getName());
                    routeResult.put("errorMessage", String.valueOf(error.getMessage()));
                }
                routeReport.put(routeResult);
            }

            report.put("acceptedColumns", acceptedReport);
            report.put("rejectedColumns", rejectedReport);
            report.put("historicalRoutes", routeReport);
            report.put("notes", "Unsupported fields and routes are expected. All provider operations were read-only queries.");
            ZipExportUtils.writeText(zip, "extended-recovery-report.json", report.toString(2));
            ZipExportUtils.writeText(zip, "README.txt",
                    "This extended recovery contains the normal library export, every additional provider field that could be safely queried together, and a report of unsupported playback-adjacent fields and historical routes.\n\n" +
                    "All operations were read-only. No device identifier, account name, local file path, or private Google Play Music database file was collected.\n");
        }

        return "Extended recovery complete: " + accepted.size() + " provider columns accepted.\n\nThe ZIP was saved successfully.";
    }

    private static Cursor requireCursor(ContentResolver resolver, Uri uri, String[] columns) {
        Cursor cursor = resolver.query(uri, columns, null, null, null);
        if (cursor == null) {
            throw new IllegalStateException("Google Play Music returned no result for " + uri);
        }
        return cursor;
    }
}
