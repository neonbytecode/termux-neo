package com.termux.app;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Parsers for the palette's user-provided sources: snippets and shell history. */
public final class PaletteSources {

    /** One saved snippet. {@code run} snippets are executed; the others are only typed. */
    public static final class Snippet {
        public final String name;
        public final String command;
        public final boolean run;

        public Snippet(String name, String command, boolean run) {
            this.name = name;
            this.command = command;
            this.run = run;
        }
    }

    public static final int HISTORY_LIMIT = 150;
    public static final int MAX_HISTORY_BYTES = 128 * 1024;
    public static final int MAX_SNIPPET_BYTES = 64 * 1024;

    /**
     * The last {@code maxBytes} bytes of a file as text.
     *
     * <p>Seeks rather than reading the whole file: {@code ~/.bash_history} grows without bound, and
     * loading it in full only to keep the tail risks an OOM. Returns "" for a missing or unreadable
     * file, since a missing snippets or history file is normal.
     */
    public static String readTail(java.io.File file, int maxBytes) {
        if (file == null || maxBytes <= 0 || !file.isFile()) return "";
        try (java.io.RandomAccessFile raf = new java.io.RandomAccessFile(file, "r")) {
            long length = raf.length();
            if (length <= 0) return "";
            int want = (int) Math.min(length, maxBytes);
            byte[] buffer = new byte[want];
            raf.seek(length - want);
            raf.readFully(buffer);
            return new String(buffer, java.nio.charset.StandardCharsets.UTF_8);
        } catch (java.io.IOException e) {
            return "";
        }
    }

    private PaletteSources() {}

    /**
     * Parse {@code ~/.termux/snippets}. One snippet per line:
     * {@code name: command} runs the command, {@code name:: command} only types it so you can edit
     * it first. Blank lines and lines starting with {@code #} are ignored.
     */
    public static List<Snippet> parseSnippets(String content) {
        List<Snippet> snippets = new ArrayList<>();
        if (content == null) return snippets;
        for (String raw : content.split("\n")) {
            String line = raw.trim();
            if (line.isEmpty() || line.startsWith("#")) continue;
            int colon = line.indexOf(':');
            if (colon <= 0) continue;
            boolean run = !(colon + 1 < line.length() && line.charAt(colon + 1) == ':');
            String name = line.substring(0, colon).trim();
            String command = line.substring(run ? colon + 1 : colon + 2).trim();
            if (!name.isEmpty() && !command.isEmpty()) snippets.add(new Snippet(name, command, run));
        }
        return snippets;
    }

    /** Serialize snippets in the existing line-oriented format, rejecting ambiguous names. */
    public static String formatSnippets(List<Snippet> snippets) {
        StringBuilder content = new StringBuilder("# Termux Neo snippets\n");
        if (snippets == null) return content.toString();
        for (Snippet snippet : snippets) {
            if (snippet == null) continue;
            String name = snippet.name == null ? "" : snippet.name.trim();
            String command = snippet.command == null ? "" : snippet.command.trim();
            if (name.isEmpty() || command.isEmpty() || name.indexOf(':') >= 0
                || name.indexOf('\n') >= 0 || command.indexOf('\n') >= 0) continue;
            content.append(name).append(snippet.run ? ": " : ":: ").append(command).append('\n');
        }
        return content.toString();
    }

    /** Newest-first unique commands from a bash history file. */
    public static List<String> parseHistory(String content, int limit) {
        List<String> commands = new ArrayList<>();
        if (content == null) return commands;
        String[] lines = content.split("\n");
        Set<String> seen = new LinkedHashSet<>();
        for (int i = lines.length - 1; i >= 0 && seen.size() < limit; i--) {
            String line = lines[i].trim();
            // Skip blanks, one-character noise and HISTTIMEFORMAT timestamp lines like "#1700000000".
            if (line.length() < 2 || line.matches("#\\d+")) continue;
            seen.add(line);
        }
        commands.addAll(seen);
        return commands;
    }
}
