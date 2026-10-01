package com.termux.app;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.HashMap;
import java.util.Map;

/** Remembers how often and how recently palette commands were used. */
final class PaletteStore {

    private static final String PREFS_NAME = "neo_palette";
    private static final String PREFIX = "u:";

    private final Context context;
    private final SharedPreferences prefs;

    PaletteStore(Context context) {
        this.context = context.getApplicationContext();
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    Map<String, PaletteSearch.Usage> load() {
        if (!NeoPreferences.paletteHistoryEnabled(context)) return new HashMap<>();
        Map<String, PaletteSearch.Usage> usage = new HashMap<>();
        for (Map.Entry<String, ?> entry : prefs.getAll().entrySet()) {
            if (!entry.getKey().startsWith(PREFIX) || !(entry.getValue() instanceof String)) continue;
            PaletteSearch.Usage parsed = parse((String) entry.getValue());
            if (parsed != null) usage.put(entry.getKey().substring(PREFIX.length()), parsed);
        }
        return usage;
    }

    void record(String id) {
        if (!NeoPreferences.paletteHistoryEnabled(context)) return;
        PaletteSearch.Usage previous = parse(prefs.getString(PREFIX + id, null));
        int count = previous == null ? 1 : previous.count + 1;
        prefs.edit().putString(PREFIX + id, count + "," + System.currentTimeMillis()).apply();
    }

    private static PaletteSearch.Usage parse(String value) {
        if (value == null) return null;
        String[] parts = value.split(",");
        if (parts.length != 2) return null;
        try {
            return new PaletteSearch.Usage(Integer.parseInt(parts[0]), Long.parseLong(parts[1]));
        } catch (NumberFormatException ignored) {
            return null;
        }
    }
}
