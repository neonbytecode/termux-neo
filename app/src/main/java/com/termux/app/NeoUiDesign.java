package com.termux.app;

import android.content.Context;

/** User-selectable visual language for Termux Neo's app chrome. */
public enum NeoUiDesign {
    NEO("neo", "Cyberpunk Neon", Shape.CHAMFERED, false, true, true, true, 8, 0.92f, 0.08f, 160,
        "Night-city blacks, hazard-yellow highlights, cyan telemetry, and clipped corners"),
    MORPHISM_GLASS("morphism_glass", "Morphism Glass macOS", Shape.GLASS, true, false, false, false, 14, 1.0f, 0.01f, 220,
        "Translucent rounded surfaces with macOS-inspired depth"),
    AURORA_STUDIO("aurora_studio", "Aurora Studio", Shape.AURORA, false, true, false, false, 18, 1.08f, 0.01f, 260,
        "Soft luminous gradients with spacious rounded controls"),
    MONO_TERMINAL("mono_terminal", "Mono Terminal", Shape.SQUARE, false, false, false, true, 2, 0.82f, 0.04f, 0,
        "Dense monochrome controls for focused command-line work"),
    SOLARIZED_FOCUS("solarized_focus", "Solarized Focus", Shape.SOFT, false, false, false, true, 10, 0.94f, 0.025f, 120,
        "Quiet rounded surfaces tuned for long reading sessions"),
    HIGH_CONTRAST("high_contrast", "High Contrast", Shape.SQUARE, false, false, false, true, 3, 1.05f, 0.03f, 0,
        "Maximum contrast with decoration and motion kept to a minimum");

    public enum Shape { CHAMFERED, GLASS, AURORA, SQUARE, SOFT }

    private static final String PREFS = "neo_ui_design";
    private static final String KEY = "design";

    public final String id;
    public final String label;
    public final Shape shape;
    public final boolean glass;
    public final boolean rounded;
    public final boolean supportsBlur;
    public final boolean supportsGlow;
    public final boolean supportsScanlines;
    public final boolean monospace;
    public final int cornerDp;
    public final float densityScale;
    public final float letterSpacing;
    public final int motionDurationMs;
    public final String description;

    NeoUiDesign(String id, String label, Shape shape, boolean supportsBlur, boolean supportsGlow,
                boolean supportsScanlines, boolean monospace, int cornerDp, float densityScale,
                float letterSpacing, int motionDurationMs, String description) {
        this.id = id;
        this.label = label;
        this.shape = shape;
        this.glass = shape == Shape.GLASS;
        this.rounded = shape != Shape.CHAMFERED && shape != Shape.SQUARE;
        this.supportsBlur = supportsBlur;
        this.supportsGlow = supportsGlow;
        this.supportsScanlines = supportsScanlines;
        this.monospace = monospace;
        this.cornerDp = cornerDp;
        this.densityScale = densityScale;
        this.letterSpacing = letterSpacing;
        this.motionDurationMs = motionDurationMs;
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

    public static void reset(Context context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY).apply();
    }

    public static boolean isGlass(Context context) {
        return current(context).glass;
    }

    public static boolean isRounded(Context context) {
        return current(context).rounded;
    }
}
