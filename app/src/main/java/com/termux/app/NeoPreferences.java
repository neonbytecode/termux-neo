package com.termux.app;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.preference.PreferenceManager;

/** Centralized preferences for optional Neo chrome effects and privacy behavior. */
public final class NeoPreferences {
    private static final String GLOW = "neo_glow_enabled";
    private static final String SCANLINES = "neo_scanlines_enabled";
    private static final String HUD = "neo_hud_enabled";
    private static final String TABS = "neo_tabs_enabled";
    private static final String REDUCE_MOTION = "neo_reduce_motion";
    private static final String PALETTE_HISTORY = "neo_palette_history_enabled";
    private static final String WELCOME_BANNER_STYLE = "neo_welcome_banner_style";

    private NeoPreferences() {}

    private static SharedPreferences prefs(Context context) {
        return PreferenceManager.getDefaultSharedPreferences(context);
    }

    public static boolean glowEnabled(Context context) { return prefs(context).getBoolean(GLOW, true); }
    public static boolean scanlinesEnabled(Context context) { return prefs(context).getBoolean(SCANLINES, true); }
    public static boolean hudEnabled(Context context) { return prefs(context).getBoolean(HUD, true); }
    public static boolean tabsEnabled(Context context) { return prefs(context).getBoolean(TABS, true); }
    public static boolean reduceMotion(Context context) { return prefs(context).getBoolean(REDUCE_MOTION, false); }
    public static boolean paletteHistoryEnabled(Context context) { return prefs(context).getBoolean(PALETTE_HISTORY, true); }
    public static NeonPrompt.BannerStyle welcomeBannerStyle(Context context) {
        String value = prefs(context).getString(WELCOME_BANNER_STYLE, NeonPrompt.BannerStyle.NEON.name());
        try {
            return NeonPrompt.BannerStyle.valueOf(value);
        } catch (IllegalArgumentException | NullPointerException ignored) {
            return NeonPrompt.BannerStyle.NEON;
        }
    }

    public static void setGlowEnabled(Context context, boolean value) { prefs(context).edit().putBoolean(GLOW, value).apply(); }
    public static void setScanlinesEnabled(Context context, boolean value) { prefs(context).edit().putBoolean(SCANLINES, value).apply(); }
    public static void setHudEnabled(Context context, boolean value) { prefs(context).edit().putBoolean(HUD, value).apply(); }
    public static void setTabsEnabled(Context context, boolean value) { prefs(context).edit().putBoolean(TABS, value).apply(); }
    public static void setReduceMotion(Context context, boolean value) { prefs(context).edit().putBoolean(REDUCE_MOTION, value).apply(); }
    public static void setPaletteHistoryEnabled(Context context, boolean value) { prefs(context).edit().putBoolean(PALETTE_HISTORY, value).apply(); }
    public static void setWelcomeBannerStyle(Context context, NeonPrompt.BannerStyle value) {
        prefs(context).edit().putString(WELCOME_BANNER_STYLE, value.name()).apply();
    }

    public static void resetAppearance(Context context) {
        prefs(context).edit()
            .putBoolean(GLOW, true)
            .putBoolean(SCANLINES, true)
            .putBoolean(HUD, true)
            .putBoolean(TABS, true)
            .putBoolean(REDUCE_MOTION, false)
            .putBoolean(PALETTE_HISTORY, true)
            .putString(WELCOME_BANNER_STYLE, NeonPrompt.BannerStyle.NEON.name())
            .apply();
        NeoUiDesign.reset(context);
    }
}
