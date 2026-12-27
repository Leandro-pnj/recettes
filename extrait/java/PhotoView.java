package com.leandro.recettes;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

final class PhotoView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF rect = new RectF();
    private final boolean square;
    final float radius;
    Bitmap bitmap;

    PhotoView(Context c, boolean square) {
        super(c);
        this.square = square;
        this.radius = Ui.dp(c, 18);
    }

    void set(Bitmap b) {
        bitmap = b;
        invalidate();
    }

    @Override
    protected void onMeasure(int w, int h) {
        if (square) {
            int size = MeasureSpec.getSize(w);
            setMeasuredDimension(size, size);
        } else {
            super.onMeasure(w, h);
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        rect.set(0, 0, getWidth(), getHeight());
        if (bitmap == null) {
            paint.setShader(null);
            paint.setColor(Ui.SOFT);
            canvas.drawRoundRect(rect, radius, radius, paint);
        } else {
            paint.setColor(0xFF000000);
            Images.drawCover(canvas, bitmap, rect, radius, paint);
        }
    }
}
