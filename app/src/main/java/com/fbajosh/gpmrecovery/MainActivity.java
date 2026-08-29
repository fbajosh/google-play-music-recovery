package com.fbajosh.gpmrecovery;

import android.app.Activity;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedWriter;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** Read-only exporter for the legacy Google Play Music content provider. */
public final class MainActivity extends Activity {
    private static final int CREATE_EXPORT = 41;
    private static final Uri AUDIO = Uri.parse("content://com.google.android.music.MusicContent/audio");
    private static final String[] COLUMNS = {"_id", "title", "artist", "album", "playCount"};
    private TextView status;
    private Button export;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(48, 48, 48, 48);
        TextView title = new TextView(this);
        title.setText("Google Play Music Recovery");
        title.setTextSize(24);
        title.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView info = new TextView(this);
        info.setText("Recovers track titles, artists, albums, and play counts from a legacy Google Play Music installation.\n\nThe app is read-only, requires no root access, and has no network permission. Keep the phone offline, then choose where to save the recovery ZIP.");
        info.setTextSize(16);
        info.setPadding(0, 36, 0, 36);
        export = new Button(this);
        export.setText("Recover library to ZIP");
        export.setOnClickListener(v -> chooseDestination());
        status = new TextView(this);
        status.setText("Ready.");
        status.setTextSize(15);
        status.setPadding(0, 32, 0, 0);
        body.addView(title);
        body.addView(info);
        body.addView(export);
        body.addView(status);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(body);
        setContentView(scroll);
    }

    private void chooseDestination() {
        String stamp = new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(new Date());
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/zip");
        intent.putExtra(Intent.EXTRA_TITLE, "google-play-music-recovery-" + stamp + ".zip");
        startActivityForResult(intent, CREATE_EXPORT);
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != CREATE_EXPORT || result != RESULT_OK || data == null || data.getData() == null) return;
        Uri destination = data.getData();
        export.setEnabled(false);
        status.setText("Recovering…");
        new Thread(() -> recover(destination)).start();
    }

    private void recover(Uri destination) {
        String message;
        try (Cursor cursor = getContentResolver().query(AUDIO, COLUMNS, null, null, null)) {
            if (cursor == null) throw new IllegalStateException("Google Play Music returned no library. Open Play Music once, wait for the library to appear, and retry.");
            try (OutputStream raw = getContentResolver().openOutputStream(destination, "w");
                 ZipOutputStream zip = new ZipOutputStream(raw)) {
                int rows = writeLibrary(zip, cursor);
                writeText(zip, "README.txt", "Recovered " + rows + " tracks from the Google Play Music content provider.\nFields: track_id, title, artist, album, play_count.\n");
                message = "Recovery complete: " + rows + " tracks.\n\nThe ZIP was saved successfully.";
            }
        } catch (Throwable error) {
            message = "Recovery failed.\n\n" + error.getClass().getSimpleName() + ": " + String.valueOf(error.getMessage());
        }
        String finalMessage = message;
        runOnUiThread(() -> { status.setText(finalMessage); export.setEnabled(true); });
    }

    private static int writeLibrary(ZipOutputStream zip, Cursor cursor) throws Exception {
        zip.putNextEntry(new ZipEntry("google-play-music-library.csv"));
        BufferedWriter csv = new BufferedWriter(new OutputStreamWriter(zip, StandardCharsets.UTF_8));
        writeCsvRow(csv, new String[]{"track_id", "title", "artist", "album", "play_count"});
        JSONArray json = new JSONArray();
        int count = 0;
        while (cursor.moveToNext()) {
            String[] values = new String[COLUMNS.length];
            JSONObject row = new JSONObject();
            for (int i = 0; i < COLUMNS.length; i++) {
                values[i] = cursor.isNull(i) ? null : cursor.getString(i);
                String publicName = i == 0 ? "track_id" : i == 4 ? "play_count" : COLUMNS[i];
                row.put(publicName, values[i] == null ? JSONObject.NULL : values[i]);
            }
            writeCsvRow(csv, values);
            json.put(row);
            count++;
        }
        csv.flush();
        zip.closeEntry();
        writeText(zip, "google-play-music-library.json", json.toString(2));
        return count;
    }

    private static void writeCsvRow(BufferedWriter out, String[] values) throws Exception {
        for (int i = 0; i < values.length; i++) {
            if (i > 0) out.write(',');
            if (values[i] != null) out.write('"' + values[i].replace("\"", "\"\"") + '"');
        }
        out.write("\r\n");
    }

    private static void writeText(ZipOutputStream zip, String name, String text) throws Exception {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(text.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }
}
