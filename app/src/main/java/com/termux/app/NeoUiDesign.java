package com.termux.app;

import android.content.Context;

/** User-selectable visual language for Termux Neo's app chrome. */
public enum NeoUiDesign {
    NEO("neo", "Neo", false, false, 0.07f, 0xff, 8, "Angular neon panels and chamfered controls"),
    MORPHISM_GLASS("morphism_glass", "Morphism Glass macOS", true, true, 0.16f, 0xe8, 14,
        "Translucent rounded surfaces with macOS-inspired depth"),
    AURORA_STUDIO("aurora_studio", "Aurora Studio", true, true, 0.24f, 0xdc, 18,
        "Soft luminous gradients with spacious rounded controls"),
    MONO_TERMINAL("mono_terminal", "Mono Terminal", false, false, 0.10f, 0xff, 4,
        "Dense monochrome controls for focused command-line work"),
    SOLARIZED_FOCUS("solarized_focus", "Solarized Focus", false, true, 0.12f, 0xee, 10,
        "Quiet rounded surfaces tuned for long reading sessions");

    private static final String PREFS = "neo_ui_design";
    private static final String KEY = "design";

    public final String id;
    public final String label;
    public final boolean glass;
    public final boolean rounded;
    public final float surfaceBlend;
    public final int surfaceAlpha;
    public final int cornerDp;
    public final String description;

    NeoUiDesign(String id, String label, boolean glass, boolean rounded, float surfaceBlend,
                int surfaceAlpha, int cornerDp, String description) {
        this.id = id;
        this.label = label;
        this.glass = glass;
        this.rounded = rounded;
        this.surfaceBlend = surfaceBlend;
        this.surfaceAlpha = surfaceAlpha;
        this.cornerDp = cornerDp;
        this.description = description;
    }

    public static NeoUiDesign current(Context context) {
        String saved = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY, NEO.id);
        for (NeoUiDesign design : values()) {
            if (design.id.equals(saved)) return design;
        }
        return NEO;
    }

    public static void set(Context context, NeoUiDesign design) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, design.id)
            .apply();
    }

    public static boolean isGlass(Context context) {
        return current(context).glass;
    }

    public static boolean isRounded(Context context) {
        return current(context).rounded;
    }
}
