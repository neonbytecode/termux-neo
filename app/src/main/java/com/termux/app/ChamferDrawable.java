package com.termux.app;

import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * A rectangle with the top-left and bottom-right corners cut at 45 degrees, the angular panel
 * shape used by the Cyberpunk 2077 UI. Draws an optional fill, an inset outline, a soft neon glow
 * around the outline and faint horizontal scanlines.
 */
public final class ChamferDrawable extends Drawable {

    private static final float SCANLINE_PERIOD_DP_FALLBACK = 3f;

    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint scanPaint = new Paint();
    private final Path path = new Path();
    private final float cut;
    private final float strokeWidth;
    private final float glowRadius;
    private final float scanPeriod;
    private final boolean hasFill;
    private final boolean hasStroke;
    private final boolean hasGlow;
    private final boolean hasScanlines;
    private int alpha = 255;

    /**
     * @param fillColor   fill color, or 0 for none
     * @param strokeColor outline color, or 0 for none
     * @param strokeWidth outline width in pixels
     * @param cut         size of each cut corner in pixels
     */
    public ChamferDrawable(int fillColor, int strokeColor, float strokeWidth, float cut) {
        this(fillColor, strokeColor, strokeWidth, cut, 0f, 0f);
    }

    /**
     * @param glowRadius  blur radius in pixels of a neon glow behind the outline (0 for none); needs API 28+
     *                    for hardware-accelerated rendering and is skipped on older versions
     * @param scanPeriod  distance in pixels between faint scanlines (0 for none)
     */
    public ChamferDrawable(int fillColor, int strokeColor, float strokeWidth, float cut, float glowRadius, float scanPeriod) {
        this.cut = cut;
        this.strokeWidth = strokeWidth;
        this.glowRadius = glowRadius;
        this.scanPeriod = scanPeriod;
        this.hasFill = fillColor != 0;
        this.hasStroke = strokeColor != 0 && strokeWidth > 0;
        this.hasGlow = hasStroke && glowRadius > 0 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P;
        this.hasScanlines = scanPeriod > 0;

        fillPaint.setStyle(Paint.Style.FILL);
        fillPaint.setColor(fillColor);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeWidth(strokeWidth);
        strokePaint.setStrokeJoin(Paint.Join.MITER);
        strokePaint.setColor(strokeColor);
        if (hasGlow) {
            glowPaint.setStyle(Paint.Style.STROKE);
            glowPaint.setStrokeWidth(strokeWidth * 2f);
            glowPaint.setColor(strokeColor);
            glowPaint.setAlpha(0x99);
            glowPaint.setMaskFilter(new BlurMaskFilter(glowRadius, BlurMaskFilter.Blur.NORMAL));
        }
        scanPaint.setColor(0x14000000);
        scanPaint.setStrokeWidth(Math.max(1f, strokeWidth));
    }

    @Override
    protected void onBoundsChange(Rect bounds) {
        // Leave room inside the bounds for the glow, since a drawable cannot paint outside its view.
        float inset = (hasStroke ? strokeWidth / 2f : 0f) + (hasGlow ? glowRadius : 0f);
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
        if (hasGlow) canvas.drawPath(path, glowPaint);
        if (hasFill) canvas.drawPath(path, fillPaint);
        if (hasScanlines) {
            int save = canvas.save();
            canvas.clipPath(path);
            Rect bounds = getBounds();
            float period = scanPeriod > 0 ? scanPeriod : SCANLINE_PERIOD_DP_FALLBACK;
            for (float y = bounds.top + period; y < bounds.bottom; y += period) {
                canvas.drawLine(bounds.left, y, bounds.right, y, scanPaint);
            }
            canvas.restoreToCount(save);
        }
        if (hasStroke) canvas.drawPath(path, strokePaint);
    }

    @Override
    public void setAlpha(int alpha) {
        this.alpha = alpha;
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
