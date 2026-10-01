package com.termux.app;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** Local-only storage for the latest and user-named workspace snapshots. */
public final class WorkspaceStore {
    private static final String PREFS = "neo_workspaces";
    private static final String LAST = "last";
    private static final String NAMED = "named:";
    public static final int MAX_NAMED = 20;

    private WorkspaceStore() {}

    public static void save(Context context, WorkspaceSnapshot snapshot) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(LAST, snapshot.encode()).apply();
    }

    public static WorkspaceSnapshot load(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        return WorkspaceSnapshot.decode(prefs.getString(LAST, null));
    }

    /** Save or replace a named snapshot. Returns false only when the collection is full. */
    public static boolean saveNamed(Context context, WorkspaceSnapshot snapshot) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String key = NAMED + snapshot.name;
        if (!prefs.contains(key) && listNamed(context).size() >= MAX_NAMED) return false;
        prefs.edit().putString(key, snapshot.encode()).apply();
        save(context, snapshot);
        return true;
    }

    public static List<WorkspaceSnapshot> listNamed(Context context) {
        return decodeNamed(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getAll());
    }

    static List<WorkspaceSnapshot> decodeNamed(Map<String, ?> entries) {
        List<WorkspaceSnapshot> snapshots = new ArrayList<>();
        for (Map.Entry<String, ?> entry : entries.entrySet()) {
            if (!entry.getKey().startsWith(NAMED) || !(entry.getValue() instanceof String)) continue;
            WorkspaceSnapshot snapshot = WorkspaceSnapshot.decode((String) entry.getValue());
            if (snapshot != null) snapshots.add(snapshot);
        }
        Collections.sort(snapshots, Comparator.comparing(snapshot -> snapshot.name.toLowerCase(java.util.Locale.ROOT)));
        return snapshots;
    }

    public static void deleteNamed(Context context, String name) {
        if (name != null) context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(NAMED + name).apply();
    }
}
