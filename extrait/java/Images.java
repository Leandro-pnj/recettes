package com.leandro.recettes;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.media.ExifInterface;
import android.util.LruCache;

import java.io.File;
import java.io.FileOutputStream;
import java.util.List;
import java.util.UUID;

/** Photos reduites a l'enregistrement et miniatures gardees en cache. */
final class Images {
    static final int MAX = 1000;
    static final int THUMB = 420;

    private static final LruCache<String, Bitmap> CACHE =
            new LruCache<String, Bitmap>((int) (Runtime.getRuntime().maxMemory() / 8)) {
                @Override
                protected int sizeOf(String key, Bitmap b) {
                    return b.getByteCount();
                }
            };

    static File file(Context c, String name) {
        File dir = new File(c.getFilesDir(), "photos");
        dir.mkdirs();
        return new File(dir, name);
    }

    private static boolean hasPhoto(Context c, Recipe r) {
        return r.photo.length() > 0 && file(c, r.photo).exists();
    }

    /** Copie une image en la reduisant a 1000 px. Renvoie son nom, ou null. */
    static String importFile(Context c, File src) {
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(src.getPath(), o);
            if (o.outWidth <= 0) return null;
            int big = Math.max(o.outWidth, o.outHeight);
            BitmapFactory.Options d = new BitmapFactory.Options();
            d.inSampleSize = 1;
            while (big / (d.inSampleSize * 2) >= MAX) d.inSampleSize *= 2;
            Bitmap b = BitmapFactory.decodeFile(src.getPath(), d);
            if (b == null) return null;
            float scale = Math.min(1f, (float) MAX / Math.max(b.getWidth(), b.getHeight()));
            Matrix m = new Matrix();
            m.postScale(scale, scale);
            m.postRotate(rotation(src));
            Bitmap out = Bitmap.createBitmap(b, 0, 0, b.getWidth(), b.getHeight(), m, true);
            String name = UUID.randomUUID().toString() + ".jpg";
            FileOutputStream s = new FileOutputStream(file(c, name));
            boolean ok;
            try {
                ok = out.compress(Bitmap.CompressFormat.JPEG, 85, s);
            } finally {
                s.close();
            }
            return ok ? name : null;
        } catch (Throwable t) {
            return null;
        }
    }

    private static int rotation(File f) {
        try {
            int o = new ExifInterface(f.getPath()).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1);
            if (o == ExifInterface.ORIENTATION_ROTATE_90) return 90;
            if (o == ExifInterface.ORIENTATION_ROTATE_180) return 180;
            if (o == ExifInterface.ORIENTATION_ROTATE_270) return 270;
        } catch (Exception e) {
            // pas d'information d'orientation
        }
        return 0;
    }

    private static String thumbKey(Recipe r) {
        return r.photo.length() > 0 ? r.photo : "titre:" + r.title;
    }

    static Bitmap cachedThumb(Recipe r) {
        return CACHE.get(thumbKey(r));
    }

    static Bitmap thumb(Context c, Recipe r) {
        String key = thumbKey(r);
        Bitmap b = CACHE.get(key);
        if (b != null) return b;
        try {
            if (hasPhoto(c, r)) {
                File dir = new File(c.getCacheDir(), "thumbs");
                dir.mkdirs();
                File small = new File(dir, r.photo);
                BitmapFactory.Options d = new BitmapFactory.Options();
                d.inPreferredConfig = Bitmap.Config.RGB_565;
                if (small.exists()) b = BitmapFactory.decodeFile(small.getPath(), d);
                if (b == null) b = makeThumb(file(c, r.photo), small);
            }
        } catch (Throwable t) {
            b = null;
        }
        if (b == null) b = placeholder(r.title, THUMB, THUMB);
        CACHE.put(key, b);
        return b;
    }

    private static Bitmap makeThumb(File src, File dest) throws Exception {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(src.getPath(), o);
        int small = Math.min(o.outWidth, o.outHeight);
        BitmapFactory.Options d = new BitmapFactory.Options();
        d.inPreferredConfig = Bitmap.Config.RGB_565;
        d.inSampleSize = 1;
        while (small / (d.inSampleSize * 2) >= THUMB) d.inSampleSize *= 2;
        Bitmap b = BitmapFactory.decodeFile(src.getPath(), d);
        if (b == null) return null;
        int side = Math.min(b.getWidth(), b.getHeight());
        Bitmap square = Bitmap.createBitmap(b, (b.getWidth() - side) / 2, (b.getHeight() - side) / 2, side, side);
        if (side > THUMB) square = Bitmap.createScaledBitmap(square, THUMB, THUMB, true);
        FileOutputStream s = new FileOutputStream(dest);
        try {
            square.compress(Bitmap.CompressFormat.JPEG, 85, s);
        } finally {
            s.close();
        }
        return square;
    }

    static Bitmap full(Context c, Recipe r) {
        try {
            if (hasPhoto(c, r)) {
                BitmapFactory.Options d = new BitmapFactory.Options();
                d.inPreferredConfig = Bitmap.Config.RGB_565;
                Bitmap b = BitmapFactory.decodeFile(file(c, r.photo).getPath(), d);
                if (b != null) return b;
            }
        } catch (Throwable t) {
            // memoire insuffisante : on garde la miniature
        }
        return hasPhoto(c, r) ? thumb(c, r) : placeholder(r.title, 800, 520);
    }

    /** Visuel des recettes sans photo : degrade pastel et premiere lettre. */
    static Bitmap placeholder(String title, int w, int h) {
        int[][] colors = {{0xFFFFD6A5, 0xFFFFADAD}, {0xFFCAFFBF, 0xFF9BF6FF}, {0xFFA0C4FF, 0xFFBDB2FF},
                {0xFFFDFFB6, 0xFFFFD6A5}, {0xFFFFC6FF, 0xFFBDB2FF}};
        int[] pair = colors[(title.hashCode() & 0x7fffffff) % colors.length];
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(b);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new LinearGradient(0, 0, w, h, pair[0], pair[1], Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, w, h, p);
        p.setShader(null);
        p.setColor(0xFF5A4A42);
        p.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        p.setTextSize(Math.min(w, h) * 0.45f);
        p.setTextAlign(Paint.Align.CENTER);
        String letter = title.trim().length() > 0 ? title.trim().substring(0, 1).toUpperCase() : "?";
        canvas.drawText(letter, w / 2f, h / 2f - (p.ascent() + p.descent()) / 2f, p);
        return b;
    }

    /** Dessine l'image en remplissant le rectangle, coins arrondis. */
    static void drawCover(Canvas canvas, Bitmap b, RectF dst, float radius, Paint paint) {
        BitmapShader shader = new BitmapShader(b, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
        float s = Math.max(dst.width() / b.getWidth(), dst.height() / b.getHeight());
        Matrix m = new Matrix();
        m.setScale(s, s);
        m.postTranslate(dst.left + (dst.width() - b.getWidth() * s) / 2f,
                dst.top + (dst.height() - b.getHeight() * s) / 2f);
        shader.setLocalMatrix(m);
        paint.setShader(shader);
        canvas.drawRoundRect(dst, radius, radius, paint);
    }

    /** Supprime les photos qui ne servent plus (vieilles de plus d'un jour). */
    static void cleanup(Context c, List<Recipe> recipes) {
        File[] files = new File(c.getFilesDir(), "photos").listFiles();
        if (files == null) return;
        long limit = System.currentTimeMillis() - 24L * 3600 * 1000;
        for (File f : files) {
            boolean used = false;
            for (Recipe r : recipes) if (f.getName().equals(r.photo)) used = true;
            if (!used && f.lastModified() < limit) f.delete();
        }
    }
}
