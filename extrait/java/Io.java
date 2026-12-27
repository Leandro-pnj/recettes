package com.leandro.recettes;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

final class Io {
    static void copy(InputStream in, OutputStream out, long max) throws IOException {
        byte[] buf = new byte[16384];
        long total = 0;
        int n;
        while ((n = in.read(buf)) > 0) {
            out.write(buf, 0, n);
            total += n;
            if (total > max) throw new IOException("Fichier trop gros");
        }
    }

    static byte[] bytes(InputStream in, int max) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[16384];
        int n;
        while (out.size() < max && (n = in.read(buf)) > 0) out.write(buf, 0, n);
        return out.toByteArray();
    }

    static String text(File f) throws IOException {
        InputStream in = new FileInputStream(f);
        try {
            return new String(bytes(in, 20 * 1024 * 1024), "UTF-8");
        } finally {
            in.close();
        }
    }
}
