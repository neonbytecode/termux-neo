package com.termux.app;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * A reader for the dpkg status database, the file {@code pkg} and {@code apt} use to record what is
 * installed.
 *
 * <p>Reading this file directly, rather than asking {@code dpkg} or {@code apt} to report, is what
 * lets the package list work without a shell. The database lives inside the app's own data
 * directory, so the app can read it, and it is a stable RFC-822 style format: blank-line
 * separated paragraphs of {@code Field: value} lines, where a line starting with a space continues
 * the previous field.
 *
 * <p>Everything here is pure text in, objects out, so the parsing and the search ranking are
 * testable on the JVM without an emulator.
 */
public final class InstalledPackages {

    /** One paragraph of the status database. */
    public static final class Entry {
        public final String name;
        public final String version;
        public final String description;
        public final String architecture;
        public final long installedSizeKb;
        public final boolean essential;

        Entry(String name, String version, String description, String architecture, long installedSizeKb,
              boolean essential) {
            this.name = name;
            this.version = version;
            this.description = description;
            this.architecture = architecture;
            this.installedSizeKb = installedSizeKb;
            this.essential = essential;
        }

        public boolean isInstalled() {
            return true;
        }

        /** A short line for a list row, never empty so a row always has something to read. */
        public String subtitle() {
            StringBuilder sb = new StringBuilder();
            if (!version.isEmpty()) sb.append(version);
            if (installedSizeKb > 0) {
                if (sb.length() > 0) sb.append("  ·  ");
                sb.append(installedSizeKb >= 1024
                    ? (installedSizeKb / 1024) + " MB"
                    : installedSizeKb + " KB");
            }
            if (essential) {
                if (sb.length() > 0) sb.append("  ·  ");
                sb.append("essential");
            }
            return sb.toString();
        }
    }

    /**
     * A candidate install: a package the manager can offer that is not necessarily installed. This
     * is what turns the list from "what you have" into something you can act on.
     */
    public static final class Candidate {
        public final String name;
        public final String label;
        public final String description;
        public final boolean essential;

        public Candidate(String name, String label, String description, boolean essential) {
            this.name = name;
            this.label = label;
            this.description = description;
            this.essential = essential;
        }
    }

    /**
     * Parse the contents of a dpkg status file.
     *
     * <p>Records that are known but not fully installed, such as a package left as
     * {@code deinstall ok config-files}, are dropped: listing them as installed would offer a
     * "remove" for something that is really only a leftover configuration.
     */
    public static List<Entry> parse(String statusText) {
        List<Entry> out = new ArrayList<>();
        if (statusText == null || statusText.isEmpty()) return out;

        Map<String, String> fields = new LinkedHashMap<>();
        for (String line : statusText.split("\n", -1)) {
            String trimmed = line.endsWith("\r") ? line.substring(0, line.length() - 1) : line;
            if (trimmed.isEmpty()) {
                Entry entry = toEntry(fields);
                if (entry != null) out.add(entry);
                fields = new LinkedHashMap<>();
                continue;
            }
            if (trimmed.charAt(0) == ' ' || trimmed.charAt(0) == '\t') {
                appendContinuation(fields, trimmed);
                continue;
            }
            int colon = trimmed.indexOf(':');
            if (colon <= 0) continue; // a stray line, not a field
            String key = trimmed.substring(0, colon);
            String value = trimmed.substring(colon + 1).trim();
            String existing = fields.get(key);
            // Continuation lines append rather than replace, which is how Description wraps.
            fields.put(key, existing == null ? value : existing + " " + value);
        }
        Entry tail = toEntry(fields);
        if (tail != null) out.add(tail);
        return out;
    }

    private static void appendContinuation(Map<String, String> fields, String line) {
        if (fields.isEmpty()) return;
        String lastKey = null;
        for (String key : fields.keySet()) lastKey = key;
        if (lastKey == null) return;
        String existing = fields.get(lastKey);
        fields.put(lastKey, existing + " " + line.trim());
    }

    private static Entry toEntry(Map<String, String> fields) {
        String name = fields.get("Package");
        if (name == null || name.isEmpty()) return null;
        String status = fields.get("Status");
        // Only a fully installed record counts.
        if (status != null && !status.equals("install ok installed")) return null;
        return new Entry(
            name,
            orEmpty(fields.get("Version")),
            orEmpty(fields.get("Description")),
            orEmpty(fields.get("Architecture")),
            parseSize(orEmpty(fields.get("Installed-Size"))),
            "yes".equals(fields.get("Essential")));
    }

    private static String orEmpty(String value) {
        return value == null ? "" : value;
    }

    /** {@code Installed-Size} is in KiB. dpkg omits it for packages that ship no files. */
    private static long parseSize(String value) {
        if (value.isEmpty()) return 0;
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** The index of the first name matching {@code query}, or -1. Empty query matches everything. */
    public static int find(List<Entry> entries, String name) {
        if (name == null) return -1;
        for (int i = 0; i < entries.size(); i++) {
            if (entries.get(i).name.equals(name)) return i;
        }
        return -1;
    }

    public static boolean isInstalled(List<Entry> entries, String name) {
        return find(entries, name) >= 0;
    }

    /**
     * Rank entries against a search query, best first.
     *
     * <p>Someone typing "py" wants Python, not a package that merely mentions Python somewhere in
     * its description, so exact and prefix name matches sort above description matches.
     */
    public static List<Entry> search(List<Entry> entries, String query) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        List<Entry> out = new ArrayList<>();
        if (q.isEmpty()) {
            out.addAll(entries);
            return out;
        }
        for (int rank = 0; rank < 4; rank++) {
            for (Entry entry : entries) {
                if (rankOf(entry, q) == rank) out.add(entry);
            }
        }
        return out;
    }

    /** 0 exact name, 1 name prefix, 2 name substring, 3 description only, -1 no match. */
    static int rankOf(Entry entry, String lowerQuery) {
        String name = entry.name.toLowerCase(Locale.ROOT);
        if (name.equals(lowerQuery)) return 0;
        if (name.startsWith(lowerQuery)) return 1;
        if (name.contains(lowerQuery)) return 2;
        if (entry.description.toLowerCase(Locale.ROOT).contains(lowerQuery)) return 3;
        return -1;
    }

    /**
     * Merge install candidates with what is installed, so a row can say plainly whether a package
     * is present. Candidates already installed are returned as installed entries instead of being
     * offered again.
     */
    public static List<Candidate> suggestions(List<Candidate> candidates, List<Entry> installed,
                                              String query) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        List<Candidate> out = new ArrayList<>();
        for (Candidate candidate : candidates) {
            if (!q.isEmpty()
                && !candidate.name.toLowerCase(Locale.ROOT).contains(q)
                && !candidate.label.toLowerCase(Locale.ROOT).contains(q)
                && !candidate.description.toLowerCase(Locale.ROOT).contains(q)) continue;
            if (isInstalled(installed, candidate.name)) continue;
            out.add(candidate);
        }
        return out;
    }

    public static List<Entry> sorted(List<Entry> entries) {
        List<Entry> out = new ArrayList<>(entries);
        Collections.sort(out, (a, b) -> a.name.compareTo(b.name));
        return out;
    }

    /** Total installed size across entries, in KiB. */
    public static long totalSizeKb(List<Entry> entries) {
        long total = 0;
        for (Entry entry : entries) total += entry.installedSizeKb;
        return total;
    }
}
