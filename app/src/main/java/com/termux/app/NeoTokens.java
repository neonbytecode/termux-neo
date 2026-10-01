package com.termux.app;

import android.content.res.Resources;

/** Shared visual tokens for the Neo chrome and command palette. */
public final class NeoTokens {
    public static final float TAB_HORIZONTAL_PADDING_DP = 12f;
    public static final float TAB_VERTICAL_PADDING_DP = 6f;
    public static final float TAB_MARGIN_DP = 4f;
    public static final float TAB_CHAMFER_DP = 8f;
    public static final float TAB_INNER_CHAMFER_DP = 4f;
    public static final float TAB_ACCENT_CHAMFER_DP = 3f;
    public static final float PALETTE_PADDING_DP = 14f;
    public static final float PALETTE_BOTTOM_PADDING_DP = 8f;
    public static final float PALETTE_CHAMFER_DP = 14f;
    public static final float PALETTE_ROW_CHAMFER_DP = 6f;
    public static final float PALETTE_HINT_CHAMFER_DP = 4f;
    public static final float PALETTE_TOP_OFFSET_DP = 40f;
    public static final float PALETTE_BOTTOM_GAP_DP = 8f;
    public static final float TOOLBAR_ACCENT_LINE_DP = 1.5f;
    public static final float TAB_GLOW_RADIUS_DP = 4.5f;
    public static final float TAB_SCANLINE_PERIOD_DP = 4f;
    public static final float MIN_TOUCH_TARGET_DP = 48f;
    public static final int ALPHA_HINT = 0x80;
    public static final int ALPHA_ACCENT_LINE = 0x88;
    public static final int ALPHA_SELECTED_TAB = 0x24;
    public static final int ALPHA_TAB_BORDER = 0x55;
    public static final int ALPHA_SELECTED_ROW = 0x2e;
    public static final int ALPHA_FOOTER = 0xa0;

    private NeoTokens() {}

    public static int dp(Resources resources, float value) {
        return Math.round(value * resources.getDisplayMetrics().density);
    }
}
