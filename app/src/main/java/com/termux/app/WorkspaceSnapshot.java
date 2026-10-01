package com.termux.app;

import java.net.URLDecoder;
import java.net.URLEncoder;
import java.io.UnsupportedEncodingException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A small, forward-versioned snapshot of the session names in one workspace. */
public final class WorkspaceSnapshot {
    private static final String VERSION = "1";

    public final String name;
    public final List<String> sessionNames;

    public WorkspaceSnapshot(String name, List<String> sessionNames) {
        this.name = name == null || name.trim().isEmpty() ? "Workspace" : name.trim();
        this.sessionNames = Collections.unmodifiableList(new ArrayList<>(sessionNames));
    }

    public String encode() {
        StringBuilder value = new StringBuilder(VERSION).append('\n').append(escape(name));
        for (String sessionName : sessionNames) value.append('\n').append(escape(sessionName));
        return value.toString();
    }

    public static WorkspaceSnapshot decode(String value) {
        if (value == null || value.isEmpty()) return null;
        String[] lines = value.split("\\n", -1);
        if (lines.length < 2 || !VERSION.equals(lines[0])) return null;
        try {
            List<String> sessions = new ArrayList<>();
            for (int i = 2; i < lines.length; i++) sessions.add(unescape(lines[i]));
            return new WorkspaceSnapshot(unescape(lines[1]), sessions);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private static String escape(String value) {
        try {
            return URLEncoder.encode(value == null ? "shell" : value, "UTF-8");
        } catch (UnsupportedEncodingException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    private static String unescape(String value) {
        try {
            return URLDecoder.decode(value, "UTF-8");
        } catch (UnsupportedEncodingException impossible) {
            throw new IllegalStateException(impossible);
        }
    }
}
