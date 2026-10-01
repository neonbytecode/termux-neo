package com.termux.app;

/** Window-size classification for adaptive Neo chrome; based on available dp, not device type. */
public final class NeoWindowClass {
    public enum Size { COMPACT, MEDIUM, EXPANDED, LARGE, EXTRA_LARGE }

    private NeoWindowClass() {}

    public static Size width(int widthDp) {
        if (widthDp < 600) return Size.COMPACT;
        if (widthDp < 840) return Size.MEDIUM;
        if (widthDp < 1200) return Size.EXPANDED;
        if (widthDp < 1600) return Size.LARGE;
        return Size.EXTRA_LARGE;
    }

    public static Size height(int heightDp) {
        if (heightDp < 480) return Size.COMPACT;
        if (heightDp < 900) return Size.MEDIUM;
        return Size.EXPANDED;
    }
}
