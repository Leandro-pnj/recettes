package com.leandro.recettes;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.view.View;

/** Anime la photo et le titre entre la grille et la recette. */
final class ZoomView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF now = new RectF();
    private final Bitmap bitmap;
    private final RectF from, to, fromTitle, toTitle;
    private final float radius, scaleFrom;
    private final StaticLayout title;
    private float progress;

    ZoomView(Context c, Bitmap bitmap, String text, RectF from, RectF to, RectF fromTitle, RectF toTitle,
             float radius, float fromTextPx, float toTextPx) {
        super(c);
        this.bitmap = bitmap;
        this.from = from;
        this.to = to;
        this.fromTitle = fromTitle;
        this.toTitle = toTitle;
        this.radius = radius;
        this.scaleFrom = fromTextPx / toTextPx;
        TextPaint tp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        tp.setTextSize(toTextPx);
        tp.setColor(Ui.INK);
        title = new StaticLayout(text, tp, Math.max(1, (int) toTitle.width()), Layout.Alignment.ALIGN_CENTER, 1f, 0f, false);
        setClickable(true);
    }

    void setProgress(float p) {
        progress = p;
        invalidate();
    }

    private static float mix(float a, float b, float p) {
        return a + (b - a) * p;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        canvas.drawColor(Color.argb((int) (255 * progress), 255, 255, 255));
        now.set(mix(from.left, to.left, progress), mix(from.top, to.top, progress),
                mix(from.right, to.right, progress), mix(from.bottom, to.bottom, progress));
        paint.setColor(0xFF000000);
        Images.drawCover(canvas, bitmap, now, radius, paint);
        float s = mix(scaleFrom, 1f, progress);
        float cx = mix(fromTitle.centerX(), toTitle.centerX(), progress);
        float top = mix(fromTitle.top, toTitle.top, progress);
        canvas.save();
        canvas.translate(cx - title.getWidth() * s / 2f, top);
        canvas.scale(s, s);
        title.draw(canvas);
        canvas.restore();
    }
}
