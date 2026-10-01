package com.termux.app;

import android.content.Context;
import android.content.SharedPreferences;

/** Local-only storage for the most recently saved workspace snapshot. */
public final class WorkspaceStore {
    private static final String PREFS = "neo_workspaces";
    private static final String LAST = "last";

    private WorkspaceStore() {}

    public static void save(Context context, WorkspaceSnapshot snapshot) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(LAST, snapshot.encode()).apply();
    }

    public static WorkspaceSnapshot load(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        return WorkspaceSnapshot.decode(prefs.getString(LAST, null));
    }
}
