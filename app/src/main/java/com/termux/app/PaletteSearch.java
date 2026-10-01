package com.termux.app;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Pure ranking logic for the command palette (no Android dependencies, unit tested). */
public final class PaletteSearch {

    /** What the palette knows about one command. */
    public static final class Entry {
        public final String id;
        public final String title;
        /** Large pools (like shell history) stay out of the default list and only appear when searching. */
        public final boolean hiddenWhenEmpty;
        /** Extra text worth finding the entry by, such as the command it types. May be empty. */
        public final String keywords;

        public Entry(String id, String title, boolean hiddenWhenEmpty) {
            this(id, title, hiddenWhenEmpty, "");
        }

        public Entry(String id, String title, boolean hiddenWhenEmpty, String keywords) {
            this.id = id;
            this.title = title;
            this.hiddenWhenEmpty = hiddenWhenEmpty;
            this.keywords = keywords == null ? "" : keywords;
        }
    }

    /** How often and how recently a command was run. */
    public static final class Usage {
        public final int count;
        public final long lastUsed;

        public Usage(int count, long lastUsed) {
            this.count = count;
            this.lastUsed = lastUsed;
        }
    }

    /** Recently used commands pinned above the default list when the query is empty. */
    static final int MAX_RECENT = 4;
    /** Each past use makes a command rank this much better, up to {@link #MAX_USAGE_BONUS_USES} uses. */
    static final int USAGE_BONUS = 2;
    static final int MAX_USAGE_BONUS_USES = 5;
    /** Extra cost for a character matched in the middle of a word rather than at its start. */
    static final int MID_WORD_PENALTY = 12;
    /** A match found only in the keywords ranks below any reasonable title match. */
    static final int KEYWORD_PENALTY = 40;
    /** Reward for the query appearing as one unbroken run in the title. */
    static final int CONTIGUOUS_BONUS = 6;
    /** Returned by {@link #titleScore} for no match; scores can go negative once bonuses apply. */
    static final int NO_MATCH = Integer.MIN_VALUE;

    private PaletteSearch() {}

    /**
     * Lower is better; -1 if {@code needle} is not a subsequence of {@code haystack}. Matches that
     * start earlier, are more contiguous and begin at word starts score better.
     */
    public static int score(String haystack, String needle) {
        int score = 0;
        int position = 0;
        int previous = -1;
        for (int i = 0; i < needle.length(); i++) {
            int found = haystack.indexOf(needle.charAt(i), position);
            if (found < 0) return -1;
            boolean continuesRun = previous >= 0 && found == previous + 1;
            // The first character costs its position; later ones cost twice the gap they skip.
            score += previous < 0 ? found : (found - previous - 1) * 2;
            // Starting a run in the middle of a word is worse than at a word start; continuing one is free.
            if (!continuesRun && found > 0 && haystack.charAt(found - 1) != ' ') score += MID_WORD_PENALTY;
            previous = found;
            position = found + 1;
        }
        return score;
    }

    /** Indexes into {@code entries}, best first. */
    public static List<Integer> search(List<Entry> entries, String query, Map<String, Usage> usage) {
        String needle = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        List<Integer> result = new ArrayList<>();

        if (needle.isEmpty()) {
            List<Integer> recent = new ArrayList<>();
            for (int i = 0; i < entries.size(); i++) {
                Entry entry = entries.get(i);
                Usage u = usage.get(entry.id);
                if (!entry.hiddenWhenEmpty && u != null && u.lastUsed > 0) recent.add(i);
            }
            Collections.sort(recent, (a, b) -> Long.compare(
                usage.get(entries.get(b).id).lastUsed, usage.get(entries.get(a).id).lastUsed));
            if (recent.size() > MAX_RECENT) recent = new ArrayList<>(recent.subList(0, MAX_RECENT));
            result.addAll(recent);
            for (int i = 0; i < entries.size(); i++) {
                if (!entries.get(i).hiddenWhenEmpty && !recent.contains(i)) result.add(i);
            }
            return result;
        }

        final List<long[]> scored = new ArrayList<>();
        for (int i = 0; i < entries.size(); i++) {
            Entry entry = entries.get(i);
            int score = titleScore(entry, needle);
            if (score == NO_MATCH) continue;
            Usage u = usage.get(entry.id);
            int uses = u == null ? 0 : Math.min(u.count, MAX_USAGE_BONUS_USES);
            long lastUsed = u == null ? 0 : u.lastUsed;
            scored.add(new long[]{score - uses * USAGE_BONUS, -lastUsed, i});
        }
        Collections.sort(scored, (a, b) -> {
            for (int k = 0; k < 3; k++) {
                if (a[k] != b[k]) return Long.compare(a[k], b[k]);
            }
            return 0;
        });
        for (long[] entry : scored) result.add((int) entry[2]);
        return result;
    }

    /**
     * Score against the title, falling back to the keywords at a penalty so that a command can be
     * found by the binary it types ("objdump") without outranking a command titled for it.
     */
    static int titleScore(Entry entry, String needle) {
        String title = entry.title.toLowerCase(Locale.ROOT);
        int score = score(title, needle);
        if (score >= 0) return title.contains(needle) ? score - CONTIGUOUS_BONUS : score;
        if (entry.keywords.isEmpty()) return NO_MATCH;
        int keyword = score(entry.keywords.toLowerCase(Locale.ROOT), needle);
        return keyword < 0 ? NO_MATCH : keyword + KEYWORD_PENALTY;
    }
}
