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
            String[] parts = ((String) entry.getValue()).split(",");
            if (parts.length != 2) continue;
            try {
                usage.put(entry.getKey().substring(PREFIX.length()),
                    new PaletteSearch.Usage(Integer.parseInt(parts[0]), Long.parseLong(parts[1])));
            } catch (NumberFormatException ignored) {
                // Corrupt entry: skip it.
            }
        }
        return usage;
    }

    void record(String id) {
        if (!NeoPreferences.paletteHistoryEnabled(context)) return;
        PaletteSearch.Usage previous = load().get(id);
        int count = previous == null ? 1 : previous.count + 1;
        prefs.edit().putString(PREFIX + id, count + "," + System.currentTimeMillis()).apply();
    }
}
