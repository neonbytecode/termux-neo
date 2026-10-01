package com.termux.app;

import android.content.Context;

/** User-selectable visual language for Termux Neo's app chrome. */
public enum NeoUiDesign {
    NEO("neo", "Neo"),
    MORPHISM_GLASS("morphism_glass", "Morphism Glass macOS");

    private static final String PREFS = "neo_ui_design";
    private static final String KEY = "design";

    public final String id;
    public final String label;

    NeoUiDesign(String id, String label) {
        this.id = id;
        this.label = label;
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
        return current(context) == MORPHISM_GLASS;
    }
}
