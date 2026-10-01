package com.termux.app;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** A bounded, reusable index for responsive transcript search. */
public final class ScrollbackSearch {
    public static final int MAX_MATCHES = 500;
    public static final int MAX_OUTPUT_CHARS = 256 * 1024;

    public static final class Result {
        public final String text;
        public final int matches;
        public final boolean truncated;

        Result(String text, int matches, boolean truncated) {
            this.text = text;
            this.matches = matches;
            this.truncated = truncated;
        }
    }

    public static final class Index {
        private final String[] lines;
        private final String[] folded;

        public Index(String transcript) {
            lines = (transcript == null ? "" : transcript).split("\\r?\\n", -1);
            folded = new String[lines.length];
            for (int i = 0; i < lines.length; i++) folded[i] = lines[i].toLowerCase(Locale.ROOT);
        }

        public Result search(String query) {
            String needle = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
            List<String> found = new ArrayList<>();
            int matches = 0;
            int chars = 0;
            boolean truncated = false;
            for (int i = 0; i < lines.length; i++) {
                if (!needle.isEmpty() && !folded[i].contains(needle)) continue;
                if (!needle.isEmpty() && matches >= MAX_MATCHES) {
                    truncated = true;
                    break;
                }
                int added = lines[i].length() + 1;
                if (chars + added > MAX_OUTPUT_CHARS) {
                    truncated = true;
                    break;
                }
                found.add(lines[i]);
                chars += added;
                if (!needle.isEmpty()) matches++;
            }
            StringBuilder output = new StringBuilder(chars + 64);
            if (!needle.isEmpty()) output.append(matches).append(truncated ? "+ matches" : " matches").append("\n\n");
            for (String line : found) output.append(line).append('\n');
            if (truncated) output.append("\nResults limited for performance. Refine the search.\n");
            return new Result(output.toString(), matches, truncated);
        }
    }

    private ScrollbackSearch() {}
}
