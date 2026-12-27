package com.leandro.recettes;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Locale;

/** Fournit aux autres applications les fichiers a partager (photos, sauvegardes). */
public class ShareProvider extends ContentProvider {
    static final String AUTHORITY = "com.leandro.recettes.fichiers";

    /** Dossier de partage, dans le cache de l'application. */
    static File dir(Context c) {
        File d = new File(c.getCacheDir(), "partage");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    /** Copie le fichier dans le dossier de partage et renvoie son adresse content://, ou null. */
    static Uri sharedUri(Context c, File source) {
        File dest = new File(dir(c), source.getName());
        if (!dest.getAbsolutePath().equals(source.getAbsolutePath())) {
            try {
                InputStream in = new FileInputStream(source);
                try {
                    OutputStream out = new FileOutputStream(dest);
                    try {
                        Io.copy(in, out, 200L * 1024 * 1024);
                    } finally {
                        out.close();
                    }
                } finally {
                    in.close();
                }
            } catch (Exception e) {
                return null;
            }
        }
        return uriFor(c, dest);
    }

    static Uri uriFor(Context c, File file) {
        return Uri.parse("content://" + AUTHORITY + "/" + Uri.encode(file.getName()));
    }

    private static File fileFor(Context c, Uri uri) {
        String name = uri.getLastPathSegment();
        if (name == null || name.length() == 0 || name.indexOf('/') >= 0 || name.indexOf('\\') >= 0
                || name.equals(".") || name.equals("..")) return null;
        return new File(dir(c), name);
    }

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public String getType(Uri uri) {
        String name = uri.getLastPathSegment();
        String lower = name == null ? "" : name.toLowerCase(Locale.US);
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) return "image/jpeg";
        if (lower.endsWith(".zip")) return "application/zip";
        if (lower.endsWith(".txt")) return "text/plain";
        return "application/octet-stream";
    }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        File f = fileFor(getContext(), uri);
        if (f == null) throw new FileNotFoundException("Fichier introuvable");
        int flags;
        if (mode != null && mode.indexOf('w') >= 0) {
            flags = ParcelFileDescriptor.MODE_CREATE | ParcelFileDescriptor.MODE_READ_WRITE
                    | ParcelFileDescriptor.MODE_TRUNCATE;
        } else {
            flags = ParcelFileDescriptor.MODE_READ_ONLY;
        }
        return ParcelFileDescriptor.open(f, flags);
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection, String[] selectionArgs, String sortOrder) {
        File f = fileFor(getContext(), uri);
        if (f == null || !f.isFile()) return null;
        if (projection == null) {
            projection = new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE};
        }
        MatrixCursor cursor = new MatrixCursor(projection, 1);
        Object[] row = new Object[projection.length];
        for (int i = 0; i < projection.length; i++) {
            if (OpenableColumns.DISPLAY_NAME.equals(projection[i])) row[i] = f.getName();
            else if (OpenableColumns.SIZE.equals(projection[i])) row[i] = f.length();
        }
        cursor.addRow(row);
        return cursor;
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        return null;
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        return 0;
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        return 0;
    }
}
