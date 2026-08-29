package com.fbajosh.gpmrecovery;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

final class InstalledApkExporter {
    private static final String PLAY_MUSIC_PACKAGE = "com.google.android.music";

    private InstalledApkExporter() {}

    @SuppressWarnings("deprecation")
    static String export(Context context, Uri destination) throws Exception {
        PackageManager manager = context.getPackageManager();
        PackageInfo packageInfo = manager.getPackageInfo(PLAY_MUSIC_PACKAGE, 0);
        ApplicationInfo appInfo = packageInfo.applicationInfo;
        if (appInfo == null || appInfo.sourceDir == null) {
            throw new IllegalStateException("Google Play Music is installed, but Android did not expose its APK path");
        }

        Set<String> uniquePaths = new LinkedHashSet<>();
        uniquePaths.add(appInfo.sourceDir);
        if (appInfo.splitSourceDirs != null) {
            for (String path : appInfo.splitSourceDirs) uniquePaths.add(path);
        }
        List<String> paths = new ArrayList<>(uniquePaths);

        JSONObject metadata = new JSONObject();
        metadata.put("packageName", PLAY_MUSIC_PACKAGE);
        metadata.put("versionName", packageInfo.versionName == null ? JSONObject.NULL : packageInfo.versionName);
        long versionCode = Build.VERSION.SDK_INT >= 28 ? packageInfo.getLongVersionCode() : packageInfo.versionCode;
        metadata.put("versionCode", versionCode);
        metadata.put("containsPrivateAppData", false);
        metadata.put("note", "These are installed application package files only. No Google Play Music database, account, library, or device identifier is included.");
        JSONArray files = new JSONArray();

        try (ZipOutputStream zip = ZipExportUtils.openZip(context, destination)) {
            byte[] buffer = new byte[64 * 1024];
            for (int i = 0; i < paths.size(); i++) {
                File source = new File(paths.get(i));
                String originalName = source.getName();
                String entryName = String.format(java.util.Locale.US, "apk/%02d-%s", i, originalName);
                zip.putNextEntry(new ZipEntry(entryName));
                try (InputStream input = new FileInputStream(source)) {
                    int read;
                    while ((read = input.read(buffer)) != -1) zip.write(buffer, 0, read);
                }
                zip.closeEntry();
                JSONObject file = new JSONObject();
                file.put("name", entryName);
                file.put("sizeBytes", source.length());
                files.put(file);
            }
            metadata.put("apkFiles", files);
            ZipExportUtils.writeText(zip, "installed-apk-metadata.json", metadata.toString(2));
            ZipExportUtils.writeText(zip, "README.txt",
                    "This archive contains the installed Google Play Music APK file(s) for personal interoperability and schema analysis. It does not contain the private music database, account credentials, library records, or device identifiers.\n\nDo not redistribute Google's APK files publicly.\n");
        }

        return "Installed Play Music package exported: " + paths.size() + " APK file(s).\n\nKeep this archive private.";
    }
}
