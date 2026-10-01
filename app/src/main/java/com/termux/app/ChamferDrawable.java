package com.termux.app;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * A rectangle with the top-left and bottom-right corners cut at 45 degrees, the angular panel
 * shape used by the Cyberpunk 2077 UI. Draws an optional fill and an optional inset outline.
 */
public final class ChamferDrawable extends Drawable {

    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final float cut;
    private final float strokeWidth;
    private final boolean hasFill;
    private final boolean hasStroke;

    /**
     * @param fillColor   fill color, or 0 for none
     * @param strokeColor outline color, or 0 for none
     * @param strokeWidth outline width in pixels
     * @param cut         size of each cut corner in pixels
     */
    public ChamferDrawable(int fillColor, int strokeColor, float strokeWidth, float cut) {
        this.cut = cut;
        this.strokeWidth = strokeWidth;
        this.hasFill = fillColor != 0;
        this.hasStroke = strokeColor != 0 && strokeWidth > 0;
        fillPaint.setStyle(Paint.Style.FILL);
        fillPaint.setColor(fillColor);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeWidth(strokeWidth);
        strokePaint.setStrokeJoin(Paint.Join.MITER);
        strokePaint.setColor(strokeColor);
    }

    @Override
    protected void onBoundsChange(Rect bounds) {
        float inset = hasStroke ? strokeWidth / 2f : 0f;
        float l = bounds.left + inset, t = bounds.top + inset, r = bounds.right - inset, b = bounds.bottom - inset;
        // Never cut more than half the shortest side, so tiny views stay valid.
        float c = Math.max(0f, Math.min(cut, Math.min(r - l, b - t) / 2f));
        path.reset();
        path.moveTo(l + c, t);
        path.lineTo(r, t);
        path.lineTo(r, b - c);
        path.lineTo(r - c, b);
        path.lineTo(l, b);
        path.lineTo(l, t + c);
        path.close();
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        if (hasFill) canvas.drawPath(path, fillPaint);
        if (hasStroke) canvas.drawPath(path, strokePaint);
    }

    @Override
    public void setAlpha(int alpha) {
        fillPaint.setAlpha(alpha);
        strokePaint.setAlpha(alpha);
        invalidateSelf();
    }

    @Override
    public void setColorFilter(@Nullable ColorFilter colorFilter) {
        fillPaint.setColorFilter(colorFilter);
        strokePaint.setColorFilter(colorFilter);
        invalidateSelf();
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
