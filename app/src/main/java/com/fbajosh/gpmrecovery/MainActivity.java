package com.fbajosh.gpmrecovery;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Offline, read-only recovery UI for legacy Google Play Music installations. */
public final class MainActivity extends Activity {
    private static final int CREATE_LIBRARY_EXPORT = 41;
    private static final int CREATE_EXTENDED_EXPORT = 42;
    private static final int CREATE_APK_EXPORT = 43;

    private TextView status;
    private Button libraryButton;
    private Button extendedButton;
    private Button apkButton;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(48, 48, 48, 48);

        TextView title = new TextView(this);
        title.setText(R.string.app_title);
        title.setTextSize(24);
        title.setGravity(Gravity.CENTER_HORIZONTAL);

        TextView info = new TextView(this);
        info.setText("Offline, read-only recovery for legacy Google Play Music installations. No root access, USB connection, or network permission is required.\n\nKeep the phone in airplane mode and choose one recovery action below.");
        info.setTextSize(16);
        info.setPadding(0, 36, 0, 28);

        libraryButton = makeButton("Recover library to ZIP", v -> chooseZip(
                CREATE_LIBRARY_EXPORT, "google-play-music-recovery-" + timestamp() + ".zip"));

        extendedButton = makeButton("Extended metadata recovery", v -> chooseZip(
                CREATE_EXTENDED_EXPORT, "google-play-music-extended-" + timestamp() + ".zip"));
        TextView extendedInfo = makeHint("Tests additional read-only provider fields and historical routes. Unsupported fields are expected and recorded in the report.");

        apkButton = makeButton("Export installed Play Music APK", v -> chooseZip(
                CREATE_APK_EXPORT, "google-play-music-installed-apk-" + timestamp() + ".zip"));
        TextView apkInfo = makeHint("Copies the installed app package—not its private database—for offline code and schema analysis.");

        status = new TextView(this);
        status.setText(R.string.ready);
        status.setTextSize(15);
        status.setPadding(0, 32, 0, 0);

        body.addView(title);
        body.addView(info);
        body.addView(libraryButton);
        body.addView(extendedButton);
        body.addView(extendedInfo);
        body.addView(apkButton);
        body.addView(apkInfo);
        body.addView(status);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(body);
        setContentView(scroll);
    }

    private Button makeButton(String text, android.view.View.OnClickListener listener) {
        Button button = new Button(this);
        button.setText(text);
        button.setOnClickListener(listener);
        return button;
    }

    private TextView makeHint(String text) {
        TextView hint = new TextView(this);
        hint.setText(text);
        hint.setTextSize(13);
        hint.setPadding(8, 4, 8, 20);
        return hint;
    }

    private static String timestamp() {
        return new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(new Date());
    }

    private void chooseZip(int requestCode, String filename) {
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/zip");
        intent.putExtra(Intent.EXTRA_TITLE, filename);
        startActivityForResult(intent, requestCode);
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (result != RESULT_OK || data == null || data.getData() == null) return;
        if (request != CREATE_LIBRARY_EXPORT && request != CREATE_EXTENDED_EXPORT && request != CREATE_APK_EXPORT) return;

        Uri destination = data.getData();
        setBusy(true, request == CREATE_APK_EXPORT ? "Copying installed APK…" : "Recovering…");
        new Thread(() -> runExport(request, destination)).start();
    }

    private void runExport(int request, Uri destination) {
        String message;
        try {
            if (request == CREATE_LIBRARY_EXPORT) {
                message = LibraryExporter.exportStandard(this, destination);
            } else if (request == CREATE_EXTENDED_EXPORT) {
                message = LibraryExporter.exportExtended(this, destination);
            } else {
                message = InstalledApkExporter.export(this, destination);
            }
        } catch (Throwable error) {
            message = "Export failed.\n\n" + error.getClass().getSimpleName() + ": " + String.valueOf(error.getMessage());
        }
        String finalMessage = message;
        runOnUiThread(() -> setBusy(false, finalMessage));
    }

    private void setBusy(boolean busy, String message) {
        libraryButton.setEnabled(!busy);
        extendedButton.setEnabled(!busy);
        apkButton.setEnabled(!busy);
        status.setText(message);
    }
}
