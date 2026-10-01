package com.termux.app;

import java.util.Locale;

/** Formats the HUD text at the end of the tab strip. Pure, so it is unit tested. */
public final class StatusText {

    private StatusText() {}

    /**
     * @param hour24      0-23
     * @param minute      0-59
     * @param batteryPercent 0-100, or a negative number when unknown
     * @param charging    whether the device is charging
     */
    public static String format(int hour24, int minute, int batteryPercent, boolean charging) {
        String time = String.format(Locale.ROOT, "%02d:%02d", hour24, minute);
        if (batteryPercent < 0) return time;
        int percent = Math.min(100, batteryPercent);
        return time + "  " + (charging ? "⚡" : "▮") + percent + "%";
    }

    /** Battery percent from the sticky battery intent extras, or -1 when they are missing or invalid. */
    public static int percent(int level, int scale) {
        if (level < 0 || scale <= 0) return -1;
        return Math.round(level * 100f / scale);
    }
}
