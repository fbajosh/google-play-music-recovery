package com.fbajosh.gpmrecovery;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

final class ZipExportUtils {
    private ZipExportUtils() {}

    static ZipOutputStream openZip(Context context, Uri destination) throws IOException {
        OutputStream output = context.getContentResolver().openOutputStream(destination, "w");
        if (output == null) throw new IOException("Android could not open the selected destination");
        return new ZipOutputStream(output);
    }

    static int writeCursorCsvAndJson(ZipOutputStream zip, Cursor cursor, String baseName) throws Exception {
        String[] columns = cursor.getColumnNames();
        zip.putNextEntry(new ZipEntry(baseName + ".csv"));
        BufferedWriter csv = new BufferedWriter(new OutputStreamWriter(zip, StandardCharsets.UTF_8));
        String[] headers = new String[columns.length];
        for (int i = 0; i < columns.length; i++) headers[i] = publicColumnName(columns[i]);
        writeCsvRow(csv, headers);

        JSONArray jsonRows = new JSONArray();
        int count = 0;
        while (cursor.moveToNext()) {
            String[] values = new String[columns.length];
            JSONObject jsonRow = new JSONObject();
            for (int i = 0; i < columns.length; i++) {
                values[i] = cursor.isNull(i) ? null : cursor.getString(i);
                jsonRow.put(headers[i], values[i] == null ? JSONObject.NULL : values[i]);
            }
            writeCsvRow(csv, values);
            jsonRows.put(jsonRow);
            count++;
        }
        csv.flush();
        zip.closeEntry();
        writeText(zip, baseName + ".json", jsonRows.toString(2));
        return count;
    }

    static int writeCursorCsv(ZipOutputStream zip, Cursor cursor, String filename) throws Exception {
        String[] columns = cursor.getColumnNames();
        zip.putNextEntry(new ZipEntry(filename));
        BufferedWriter csv = new BufferedWriter(new OutputStreamWriter(zip, StandardCharsets.UTF_8));
        String[] headers = new String[columns.length];
        for (int i = 0; i < columns.length; i++) headers[i] = publicColumnName(columns[i]);
        writeCsvRow(csv, headers);
        int count = 0;
        while (cursor.moveToNext()) {
            String[] values = new String[columns.length];
            for (int i = 0; i < columns.length; i++) values[i] = cursor.isNull(i) ? null : cursor.getString(i);
            writeCsvRow(csv, values);
            count++;
        }
        csv.flush();
        zip.closeEntry();
        return count;
    }

    static void writeText(ZipOutputStream zip, String name, String text) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(text.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }

    private static String publicColumnName(String column) {
        if ("_id".equals(column)) return "track_id";
        if ("playCount".equals(column)) return "play_count";
        return column;
    }

    private static void writeCsvRow(BufferedWriter out, String[] values) throws IOException {
        for (int i = 0; i < values.length; i++) {
            if (i > 0) out.write(',');
            if (values[i] != null) out.write('"' + values[i].replace("\"", "\"\"") + '"');
        }
        out.write("\r\n");
    }
}
